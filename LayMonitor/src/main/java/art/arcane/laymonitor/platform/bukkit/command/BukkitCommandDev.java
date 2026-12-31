package art.arcane.laymonitor.platform.bukkit.command;

import art.arcane.volmlib.util.bukkit.WorldIdentity;
import art.arcane.laymonitor.platform.bukkit.BukkitLayMonitorWorld;
import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.action.Action;
import art.arcane.laymonitor.api.action.ActionParams;
import art.arcane.laymonitor.api.action.ActionTicket;
import art.arcane.laymonitor.api.feature.Feature;
import art.arcane.laymonitor.api.sampler.Sampler;
import art.arcane.laymonitor.api.tweak.Tweak;
import art.arcane.laymonitor.content.action.ActionCollectGarbage;
import art.arcane.laymonitor.content.action.ActionHopperNetworkNormalize;
import art.arcane.laymonitor.content.action.ActionIncidentPlaybook;
import art.arcane.laymonitor.content.action.ActionPrewarmCriticalChunks;
import art.arcane.laymonitor.content.action.ActionPurgeChunks;
import art.arcane.laymonitor.content.action.ActionPurgeEntities;
import art.arcane.laymonitor.content.action.ActionQuarantineHotChunks;
import art.arcane.laymonitor.content.action.ActionTrimEntitiesByAgePriority;
import art.arcane.laymonitor.content.action.ActionUnknown;
import art.arcane.laymonitor.content.feature.FeatureCropFastForward;
import art.arcane.laymonitor.content.feature.FeatureLazyGravity;
import art.arcane.laymonitor.core.bridge.BridgeHealthReport;
import art.arcane.laymonitor.core.controller.ActionController;
import art.arcane.laymonitor.core.controller.FeatureController;
import art.arcane.laymonitor.core.controller.SampleController;
import art.arcane.laymonitor.core.controller.TweakController;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.localization.catalog.CommandMessages;
import art.arcane.laymonitor.localization.catalog.DevMessages;
import art.arcane.laymonitor.model.AreaActionParams;
import art.arcane.laymonitor.nms.NmsBridges;
import art.arcane.laymonitor.platform.bukkit.BukkitCommandSender;
import art.arcane.laymonitor.util.common.scheduling.J;
import art.arcane.laymonitor.util.plugin.VolmitSender;
import art.arcane.laymonitor.util.project.registry.Registry;
import art.arcane.volmlib.nativelib.monitor.NativeMonitor;
import art.arcane.volmlib.util.bukkit.WorldIdentity;
import art.arcane.volmlib.util.localization.MessageArgument;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class BukkitCommandDev {
  private static final List<String> TEST_ACTION_ORDER = List.of(
      ActionCollectGarbage.ID,
      ActionPrewarmCriticalChunks.ID,
      ActionQuarantineHotChunks.ID,
      ActionHopperNetworkNormalize.ID,
      ActionTrimEntitiesByAgePriority.ID,
      ActionPurgeEntities.ID,
      ActionPurgeChunks.ID
  );
  private static final Set<String> EXCLUDED_ACTION_IDS = Set.of(
      ActionIncidentPlaybook.ID,
      ActionUnknown.ID
  );
  private static final List<String> VERIFY_SAMPLER_IDS = List.of(
      "crop-fast-forward",
      "lazy-gravity-skipped",
      "hopper-chain-coalescing",
      "spawner-light-cache-skipped",
      "pdc-write-batcher",
      "explosion-packet-reduction",
      "per-world-tick-time",
      "world-save-event-interval"
  );

  public void testAll(VolmitSender sender, int radius) {
    VolmitSender commandSender = sender;
    Player executingPlayer = BukkitCommandSender.player(sender);
    World world = executingPlayer.getWorld();
    int safeRadius = Math.max(0, Math.min(radius, 6));
    ActionController actionController = LayMonitor.controller(ActionController.class);
    if (actionController == null || actionController.getActions() == null) {
      LayMonitorLanguage.sendPrefixed(commandSender, CommandMessages.ACTION_CONTROLLER_UNAVAILABLE);
      return;
    }

    sendRuntimeAudit(commandSender, actionController);

    List<ActionTestStep> steps = buildTestSteps(actionController, world, executingPlayer, safeRadius);
    if (steps.isEmpty()) {
      LayMonitorLanguage.sendPrefixed(commandSender, DevMessages.ACTIONS_NONE);
      return;
    }

    List<String> uncoveredActions = findUncoveredEnabledActions(actionController);
    LayMonitorLanguage.sendPrefixed(
        commandSender,
        DevMessages.SUITE_SCOPE,
        MessageArgument.untrusted("world", world.getName()),
        MessageArgument.untrusted("radius", safeRadius)
    );
    LayMonitorLanguage.sendPrefixed(
        commandSender,
        DevMessages.SUITE_QUEUEING,
        MessageArgument.untrusted("count", steps.size())
    );
    if (!uncoveredActions.isEmpty()) {
      LayMonitorLanguage.sendPrefixed(
          commandSender,
          DevMessages.SUITE_UNCOVERED,
          MessageArgument.untrusted("actions", String.join(", ", uncoveredActions))
      );
    }

    queueStep(commandSender, steps, 0);
  }

  public void verify(VolmitSender sender) {
    VolmitSender out = sender;
    LayMonitorLanguage.sendPrefixed(out, DevMessages.VERIFY_HEADER);
    LayMonitorLanguage.send(out, J.isFoliaThreading() ? DevMessages.VERIFY_PLATFORM_FOLIA : DevMessages.VERIFY_PLATFORM_SINGLE);

    verifyBridge(out);
    verifySamplers(out);
    verifyCropObservational(out);
    verifyLazyGravity(out, () -> LayMonitorLanguage.sendPrefixed(out, DevMessages.VERIFY_COMPLETE));
  }

  private void verifyBridge(VolmitSender out) {
    NativeMonitor bridge = NmsBridges.get();
    if (bridge == null) {
      LayMonitorLanguage.send(
          out,
          DevMessages.BRIDGE_SKIPPED,
          MessageArgument.untrusted("reason", NmsBridges.failureReason())
      );
      return;
    }

    BridgeHealthReport report = LayMonitor.bridgeRegistry().snapshotHealth();
    boolean healthy = report.unavailableCount() == 0;
    LayMonitorLanguage.send(
        out,
        healthy ? DevMessages.BRIDGE_PASS : DevMessages.BRIDGE_FAIL,
        MessageArgument.untrusted("available", report.availableCount()),
        MessageArgument.untrusted("unavailable", report.unavailableCount())
    );
    if (!healthy) {
      for (BridgeHealthReport.BridgeHealthEntry entry : report.entries()) {
        if (!entry.available()) {
          LayMonitorLanguage.send(
              out,
              DevMessages.BRIDGE_FAILURE,
              MessageArgument.untrusted("id", entry.logicalId()),
              MessageArgument.untrusted("reason", entry.failureReason())
          );
        }
      }
    }

    FeatureLazyGravity gravity = LayMonitor.feature(FeatureLazyGravity.class);
    if (gravity != null) {
      boolean hookActive = !gravity.isMeasurementOnly();
      LayMonitorLanguage.send(out, hookActive ? DevMessages.HOOKS_PASS : DevMessages.HOOKS_WARN);
    }
    LayMonitorLanguage.send(out, DevMessages.HOOKS_RESET);
  }

  private void verifySamplers(VolmitSender out) {
    int missing = 0;
    int invalid = 0;
    List<String> values = new ArrayList<>();
    for (String id : VERIFY_SAMPLER_IDS) {
      Sampler sampler = LayMonitor.sampler(id);
      if (sampler == null) {
        missing++;
        LayMonitorLanguage.send(out, DevMessages.SAMPLER_MISSING, MessageArgument.untrusted("id", id));
        continue;
      }

      double value = sampler.sample();
      if (Double.isNaN(value) || Double.isInfinite(value) || value < 0D) {
        invalid++;
        LayMonitorLanguage.send(
            out,
            DevMessages.SAMPLER_INVALID,
            MessageArgument.untrusted("id", id),
            MessageArgument.untrusted("value", value)
        );
        continue;
      }

      values.add(id + "=" + sampler.format(value));
    }

    boolean pass = missing == 0 && invalid == 0;
    LayMonitorLanguage.send(
        out,
        pass ? DevMessages.SAMPLERS_PASS : DevMessages.SAMPLERS_FAIL,
        MessageArgument.untrusted("checked", VERIFY_SAMPLER_IDS.size()),
        MessageArgument.untrusted("missing", missing),
        MessageArgument.untrusted("invalid", invalid)
    );
    if (!values.isEmpty()) {
      LayMonitorLanguage.send(
          out,
          DevMessages.SAMPLER_VALUES,
          MessageArgument.untrusted("values", String.join(", ", values))
      );
    }
  }

  private void verifyCropObservational(VolmitSender out) {
    FeatureCropFastForward crop = LayMonitor.feature(FeatureCropFastForward.class);
    if (crop == null) {
      LayMonitorLanguage.send(out, DevMessages.CROP_SKIPPED);
      return;
    }

    Sampler sampler = LayMonitor.sampler("crop-fast-forward");
    String rate = sampler == null ? "n/a" : sampler.format(sampler.sample());
    LayMonitorLanguage.send(
        out,
        DevMessages.CROP_INFO,
        MessageArgument.untrusted("enabled", crop.isEnabled()),
        MessageArgument.untrusted("rate", rate)
    );
    LayMonitorLanguage.send(out, DevMessages.CROP_OBSERVE);
  }

  private void verifyLazyGravity(VolmitSender out, Runnable onDone) {
    FeatureLazyGravity gravity = LayMonitor.feature(FeatureLazyGravity.class);
    if (gravity == null) {
      LayMonitorLanguage.send(out, DevMessages.GRAVITY_NOT_REGISTERED);
      onDone.run();
      return;
    }
    if (Bukkit.getWorlds().isEmpty()) {
      LayMonitorLanguage.send(out, DevMessages.GRAVITY_NO_WORLDS);
      onDone.run();
      return;
    }

    World world = Bukkit.getWorlds().get(0);
    Location base = world.getSpawnLocation();
    GravityProbe probe = new GravityProbe(out, world, base.getBlockX(), base.getBlockZ(), onDone);
    if (!J.runChunk(world, probe.chunkX(), probe.chunkZ(), () -> dropGravityProbe(probe))) {
      LayMonitor.reportError(new IllegalStateException("Failed to schedule lazy-gravity verification at the world spawn chunk"));
      onDone.run();
    }
  }

  private void dropGravityProbe(GravityProbe probe) {
    World world = probe.world();
    int groundY = world.getHighestBlockYAt(probe.x(), probe.z());
    int spawnY = Math.min(world.getMaxHeight() - 2, groundY + 20);
    if (spawnY <= groundY + 2) {
      LayMonitorLanguage.send(
          probe.out(),
          DevMessages.GRAVITY_NO_HEADROOM,
          MessageArgument.untrusted("ground_y", groundY)
      );
      probe.onDone().run();
      return;
    }

    Location dropAt = new Location(world, probe.x() + 0.5D, spawnY, probe.z() + 0.5D);
    FallingBlock falling = world.spawnFallingBlock(dropAt, Material.SAND.createBlockData());
    LayMonitorLanguage.send(
        probe.out(),
        DevMessages.GRAVITY_DROPPED,
        MessageArgument.untrusted("spawn_y", spawnY),
        MessageArgument.untrusted("ground_y", groundY)
    );

    if (!J.runChunk(world, probe.chunkX(), probe.chunkZ(), () -> finishGravityProbe(probe, falling, groundY), 100)) {
      LayMonitor.reportError(new IllegalStateException("Failed to schedule lazy-gravity landing check at the world spawn chunk"));
      probe.onDone().run();
    }
  }

  private void finishGravityProbe(GravityProbe probe, FallingBlock falling, int groundY) {
    boolean landed = falling.isDead() || !falling.isValid();
    LayMonitorLanguage.send(probe.out(), landed ? DevMessages.GRAVITY_PASS : DevMessages.GRAVITY_FAIL);
    if (!landed) {
      falling.remove();
    }
    Block landingBlock = probe.world().getBlockAt(probe.x(), groundY + 1, probe.z());
    if (landingBlock.getType() == Material.SAND) {
      landingBlock.setType(Material.AIR);
    }
    probe.onDone().run();
  }

  private void sendRuntimeAudit(VolmitSender commandSender, ActionController actionController) {
    FeatureController featureController = LayMonitor.controller(FeatureController.class);
    TweakController tweakController = LayMonitor.controller(TweakController.class);
    SampleController sampleController = LayMonitor.controller(SampleController.class);

    int registeredFeatures = size(featureController == null ? null : featureController.getFeatures());
    int enabledFeatures = countEnabledFeatures(featureController == null ? null : featureController.getFeatures());
    int activeFeatures = featureController == null || featureController.getActiveFeatures() == null ? 0 : featureController.getActiveFeatures().size();

    int registeredTweaks = size(tweakController == null ? null : tweakController.getTweaks());
    int enabledTweaks = countEnabledTweaks(tweakController == null ? null : tweakController.getTweaks());
    int activeTweaks = tweakController == null || tweakController.getActiveTweaks() == null ? 0 : tweakController.getActiveTweaks().size();

    int registeredSamplers = size(sampleController == null ? null : sampleController.getSamplers());
    int registeredActions = size(actionController.getActions());
    int enabledActions = countEnabledActions(actionController.getActions());

    LayMonitorLanguage.sendPrefixed(commandSender, DevMessages.AUDIT_HEADER);
    LayMonitorLanguage.sendPrefixed(
        commandSender,
        DevMessages.AUDIT_FEATURES,
        MessageArgument.untrusted("registered", registeredFeatures),
        MessageArgument.untrusted("enabled", enabledFeatures),
        MessageArgument.untrusted("active", activeFeatures)
    );
    LayMonitorLanguage.sendPrefixed(
        commandSender,
        DevMessages.AUDIT_TWEAKS,
        MessageArgument.untrusted("registered", registeredTweaks),
        MessageArgument.untrusted("enabled", enabledTweaks),
        MessageArgument.untrusted("active", activeTweaks)
    );
    LayMonitorLanguage.sendPrefixed(
        commandSender,
        DevMessages.AUDIT_SAMPLERS,
        MessageArgument.untrusted("registered", registeredSamplers)
    );
    LayMonitorLanguage.sendPrefixed(
        commandSender,
        DevMessages.AUDIT_ACTIONS,
        MessageArgument.untrusted("registered", registeredActions),
        MessageArgument.untrusted("enabled", enabledActions)
    );
    LayMonitorLanguage.sendPrefixed(
        commandSender,
        DevMessages.AUDIT_EXCLUDED,
        MessageArgument.untrusted("incident", ActionIncidentPlaybook.ID),
        MessageArgument.untrusted("unknown", ActionUnknown.ID)
    );
  }

  private List<ActionTestStep> buildTestSteps(ActionController actionController, World world, Player executingPlayer, int radius) {
    List<ActionTestStep> steps = new ArrayList<>();
    Registry<Action<?>> registry = actionController.getActions();
    if (registry == null) {
      return steps;
    }

    for (String actionId : TEST_ACTION_ORDER) {
      Action<?> action = registry.get(actionId);
      if (action == null || !action.isEnabled()) {
        continue;
      }

      ActionParams params = prepareParams(actionId, action.getDefaultParams(), world, executingPlayer, radius);
      steps.add(new ActionTestStep(action, params));
    }

    return steps;
  }

  private List<String> findUncoveredEnabledActions(ActionController actionController) {
    List<String> uncovered = new ArrayList<>();
    Registry<Action<?>> registry = actionController.getActions();
    if (registry == null) {
      return uncovered;
    }

    Set<String> covered = new HashSet<>(TEST_ACTION_ORDER);
    List<Action<?>> actions = new ArrayList<>(registry.all());
    actions.sort(Comparator.comparing(Action::getId));
    for (Action<?> action : actions) {
      if (action == null || !action.isEnabled()) {
        continue;
      }

      if (covered.contains(action.getId()) || EXCLUDED_ACTION_IDS.contains(action.getId())) {
        continue;
      }

      uncovered.add(action.getId());
    }

    return uncovered;
  }

  private ActionParams prepareParams(String actionId, ActionParams params, World world, Player executingPlayer, int radius) {
    if (ActionPurgeEntities.ID.equals(actionId) && params instanceof ActionPurgeEntities.Params purgeEntitiesParams) {
      AreaActionParams area = purgeEntitiesParams.getArea();
      if (area == null) {
        area = AreaActionParams.builder().build();
        purgeEntitiesParams.setArea(area);
      }

      area.selectLoadedRadius(
          new BukkitLayMonitorWorld(world),
          executingPlayer.getLocation().getChunk().getX(),
          executingPlayer.getLocation().getChunk().getZ(),
          radius
      );
      return purgeEntitiesParams;
    }

    if (ActionPurgeChunks.ID.equals(actionId) && params instanceof ActionPurgeChunks.Params purgeChunksParams) {
      AreaActionParams area = purgeChunksParams.getArea();
      if (area == null) {
        area = AreaActionParams.builder().build();
        purgeChunksParams.setArea(area);
      }

      area.selectLoadedRadius(
          new BukkitLayMonitorWorld(world),
          executingPlayer.getLocation().getChunk().getX(),
          executingPlayer.getLocation().getChunk().getZ(),
          radius
      );
      return purgeChunksParams;
    }

    if (ActionQuarantineHotChunks.ID.equals(actionId) && params instanceof ActionQuarantineHotChunks.Params quarantineParams) {
      quarantineParams.withWorld(WorldIdentity.serialize(world));
      quarantineParams.setMaxChunks(Math.min(quarantineParams.getMaxChunks(), 8));
      return quarantineParams;
    }

    if (ActionHopperNetworkNormalize.ID.equals(actionId) && params instanceof ActionHopperNetworkNormalize.Params normalizeParams) {
      normalizeParams.withWorld(world == null ? null : WorldIdentity.serialize(world));
      normalizeParams.setMaxChunks(Math.min(normalizeParams.getMaxChunks(), 8));
      return normalizeParams;
    }

    if (ActionTrimEntitiesByAgePriority.ID.equals(actionId) && params instanceof ActionTrimEntitiesByAgePriority.Params trimParams) {
      trimParams.withWorld(WorldIdentity.serialize(world));
      trimParams.setMaxTrim(Math.min(trimParams.getMaxTrim(), 128));
      trimParams.setMaxTrimPerChunk(Math.min(trimParams.getMaxTrimPerChunk(), 4));
      return trimParams;
    }

    if (ActionPrewarmCriticalChunks.ID.equals(actionId) && params instanceof ActionPrewarmCriticalChunks.Params prewarmParams) {
      prewarmParams.withWorld(WorldIdentity.serialize(world));
      prewarmParams.setMaxChunks(Math.min(prewarmParams.getMaxChunks(), 8));
      return prewarmParams;
    }

    return params;
  }

  private void queueStep(VolmitSender commandSender, List<ActionTestStep> steps, int index) {
    if (index >= steps.size()) {
      LayMonitorLanguage.sendPrefixed(commandSender, DevMessages.SUITE_FINISHED);
      return;
    }

    ActionTestStep step = steps.get(index);
    Action<?> action = step.action();
    if (action == null || !action.isEnabled()) {
      LayMonitorLanguage.sendPrefixed(
          commandSender,
          DevMessages.SUITE_SKIPPED,
          MessageArgument.untrusted("index", index + 1),
          MessageArgument.untrusted("total", steps.size()),
          MessageArgument.untrusted("action", action == null ? "unknown-action" : action.getId())
      );
      queueStep(commandSender, steps, index + 1);
      return;
    }

    ActionTicket<?> ticket;
    try {
      ticket = action.createForceful(step.params());
    } catch (Throwable e) {
      String detail = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage());
      LayMonitorLanguage.sendPrefixed(
          commandSender,
          DevMessages.SUITE_CREATE_FAILED,
          MessageArgument.untrusted("index", index + 1),
          MessageArgument.untrusted("total", steps.size()),
          MessageArgument.untrusted("action", action.getId()),
          MessageArgument.untrusted("detail", detail)
      );
      LayMonitor.reportError(e);
      queueStep(commandSender, steps, index + 1);
      return;
    }

    Action<?> queuedAction = action;
    ticket.onStart((started) -> LayMonitorLanguage.sendPrefixed(
            commandSender,
            DevMessages.SUITE_STARTING,
            MessageArgument.untrusted("index", index + 1),
            MessageArgument.untrusted("total", steps.size()),
            MessageArgument.untrusted("action", queuedAction.getId())
        ))
        .onTerminal((completed) -> {
          if (completed.isFailed()) {
            Throwable failure = completed.getFailure();
            String detail = failure == null
                ? "unknown failure"
                : failure.getClass().getSimpleName()
                + (failure.getMessage() == null ? "" : " - " + failure.getMessage());
            LayMonitorLanguage.sendPrefixed(
                commandSender,
                DevMessages.SUITE_FAILED,
                MessageArgument.untrusted("index", index + 1),
                MessageArgument.untrusted("total", steps.size()),
                MessageArgument.untrusted("action", queuedAction.getId()),
                MessageArgument.untrusted("detail", detail)
            );
          } else {
            LayMonitorLanguage.sendPrefixed(
                commandSender,
                DevMessages.SUITE_COMPLETED,
                MessageArgument.untrusted("index", index + 1),
                MessageArgument.untrusted("total", steps.size()),
                MessageArgument.untrusted("message", completedMessage(queuedAction, completed))
            );
          }
          queueStep(commandSender, steps, index + 1);
        });

    LayMonitorLanguage.sendPrefixed(
        commandSender,
        DevMessages.SUITE_QUEUED,
        MessageArgument.untrusted("index", index + 1),
        MessageArgument.untrusted("total", steps.size()),
        MessageArgument.untrusted("action", action.getId())
    );
    ticket.queue();
  }

  @SuppressWarnings({"rawtypes", "unchecked"})
  private String completedMessage(Action<?> action, ActionTicket<?> ticket) {
    return ((Action) action).getCompletedMessage((ActionTicket) ticket);
  }

  private int size(Registry<?> registry) {
    return registry == null ? 0 : registry.size();
  }

  private int countEnabledFeatures(Registry<Feature> registry) {
    if (registry == null) {
      return 0;
    }

    int enabled = 0;
    for (Feature feature : registry.all()) {
      if (feature != null && feature.isEnabled()) {
        enabled++;
      }
    }
    return enabled;
  }

  private int countEnabledTweaks(Registry<Tweak> registry) {
    if (registry == null) {
      return 0;
    }

    int enabled = 0;
    for (Tweak tweak : registry.all()) {
      if (tweak != null && tweak.isEnabled()) {
        enabled++;
      }
    }
    return enabled;
  }

  private int countEnabledActions(Registry<Action<?>> registry) {
    if (registry == null) {
      return 0;
    }

    int enabled = 0;
    for (Action<?> action : registry.all()) {
      if (action != null && action.isEnabled()) {
        enabled++;
      }
    }
    return enabled;
  }

  private record ActionTestStep(Action<?> action, ActionParams params) {
  }

  private record GravityProbe(VolmitSender out, World world, int x, int z, Runnable onDone) {
    private int chunkX() {
      return x >> 4;
    }

    private int chunkZ() {
      return z >> 4;
    }
  }
}
