package art.arcane.laymonitor.content.directorcommand;

import art.arcane.laymonitor.api.action.Action;
import art.arcane.laymonitor.content.action.ActionCaptureProfile;
import art.arcane.laymonitor.content.action.ActionCollectGarbage;
import art.arcane.laymonitor.content.action.ActionIncidentPlaybook;
import art.arcane.laymonitor.content.action.ActionPrewarmCriticalChunks;
import art.arcane.laymonitor.content.action.ActionHopperNetworkNormalize;
import art.arcane.laymonitor.content.action.ActionPurgeChunks;
import art.arcane.laymonitor.content.action.ActionPurgeEntities;
import art.arcane.laymonitor.content.action.ActionQuarantineHotChunks;
import art.arcane.laymonitor.content.action.ActionTrimEntitiesByAgePriority;
import art.arcane.laymonitor.core.controller.ActionController;
import art.arcane.laymonitor.core.controller.LayMonitorComponents;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.localization.catalog.CommandMessages;
import art.arcane.laymonitor.platform.ChunkHost;
import art.arcane.laymonitor.platform.GameLocation;
import art.arcane.laymonitor.platform.LayMonitorPlatform;
import art.arcane.laymonitor.platform.LayMonitorPlatforms;
import art.arcane.laymonitor.platform.LayMonitorWorld;
import art.arcane.laymonitor.platform.WorldHost;
import art.arcane.laymonitor.util.plugin.VolmitSender;
import art.arcane.laymonitor.util.project.config.ConfigLocalization;
import art.arcane.volmlib.util.localization.MessageArgument;

import java.util.Comparator;
import java.util.NoSuchElementException;
import java.util.Optional;

/**
 * The {@code /laymonitor action} commands that run the same on every platform.
 */
final class ActionCommands {
  private ActionCommands() {
  }

  static void captureProfile(VolmitSender sender, int seconds) {
    Action<ActionCaptureProfile.Params> action = LayMonitorComponents.action(ActionCaptureProfile.ID);
    if (action == null) {
      LayMonitorLanguage.sendPrefixed(sender, CommandMessages.ACTION_CONTROLLER_UNAVAILABLE);
      return;
    }
    action.create(action.getDefaultParams().setSeconds(seconds), sender).queue();
  }

  static void collectGarbage(VolmitSender sender) {
    Action<ActionCollectGarbage.Params> action = LayMonitorComponents.action(ActionCollectGarbage.ID);
    if (action == null) {
      LayMonitorLanguage.sendPrefixed(sender, CommandMessages.ACTION_CONTROLLER_UNAVAILABLE);
      return;
    }
    action.create(action.getDefaultParams(), sender).queue();
  }

  static void purgeChunks(VolmitSender sender, String world) {
    Action<ActionPurgeChunks.Params> action = LayMonitorComponents.action(ActionPurgeChunks.ID);
    if (action == null) {
      LayMonitorLanguage.sendPrefixed(sender, CommandMessages.ACTION_CONTROLLER_UNAVAILABLE);
      return;
    }
    ActionPurgeChunks.Params params = action.getDefaultParams();

    if (!world.equals("ALL")) {
      params.withWorld(worldKey(world));
    }

    action.create(params, sender).queue();
  }

  static void quarantineHotChunks(VolmitSender sender, int maxChunks, double minScore, String world) {
    Action<ActionQuarantineHotChunks.Params> action = LayMonitorComponents.action(ActionQuarantineHotChunks.ID);
    if (action == null) {
      LayMonitorLanguage.sendPrefixed(sender, CommandMessages.ACTION_CONTROLLER_UNAVAILABLE);
      return;
    }
    ActionQuarantineHotChunks.Params params = action.getDefaultParams()
        .setMaxChunks(Math.max(1, Math.min(maxChunks, 256)))
        .setMinimumChunkScore(Math.max(0D, minScore));

    if (!world.equals("ALL")) {
      params.withWorld(worldKey(world));
    }

    action.create(params, sender).queue();
  }

  static void hopperNetworkNormalize(VolmitSender sender, int maxChunks, double minHopperUpdates, String world) {
    Action<ActionHopperNetworkNormalize.Params> action = LayMonitorComponents.action(ActionHopperNetworkNormalize.ID);
    if (action == null) {
      LayMonitorLanguage.sendPrefixed(sender, CommandMessages.ACTION_CONTROLLER_UNAVAILABLE);
      return;
    }
    ActionHopperNetworkNormalize.Params params = action.getDefaultParams()
        .setMaxChunks(Math.max(1, Math.min(maxChunks, 256)))
        .setMinimumHopperUpdatesPerChunk(Math.max(1D, minHopperUpdates));

    if (!world.equals("ALL")) {
      params.withWorld(worldKey(world));
    }

    action.create(params, sender).queue();
  }

  static void prewarmCriticalChunks(VolmitSender sender, int maxChunks, int neighborRadius, String world) {
    Action<ActionPrewarmCriticalChunks.Params> action = LayMonitorComponents.action(ActionPrewarmCriticalChunks.ID);
    if (action == null) {
      LayMonitorLanguage.sendPrefixed(sender, CommandMessages.ACTION_CONTROLLER_UNAVAILABLE);
      return;
    }
    ActionPrewarmCriticalChunks.Params params = action.getDefaultParams()
        .setMaxChunks(Math.max(1, Math.min(maxChunks, 512)))
        .setNeighborRadius(Math.max(0, Math.min(neighborRadius, 4)));

    if (!world.equals("ALL")) {
      params.withWorld(worldKey(world));
    }

    action.create(params, sender).queue();
  }

  static void incidentPlaybook(VolmitSender sender, boolean includeGC, int tier, String world) {
    Action<ActionIncidentPlaybook.Params> action = LayMonitorComponents.action(ActionIncidentPlaybook.ID);
    if (action == null) {
      LayMonitorLanguage.sendPrefixed(sender, CommandMessages.ACTION_CONTROLLER_UNAVAILABLE);
      return;
    }
    ActionIncidentPlaybook.Params params = action.getDefaultParams()
        .setIncludeGarbageCollection(includeGC)
        .setTierOverride(Math.max(-1, Math.min(2, tier)));

    if (!world.equals("ALL")) {
      params.setWorld(world.trim());
    }

    action.create(params, sender).queue();
  }

  private static String worldKey(String world) {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    ChunkHost chunks = platform == null ? null : platform.chunkHost().orElse(null);
    if (chunks == null) {
      throw new NoSuchElementException("No world " + world);
    }
    LayMonitorWorld resolved = chunks.world(world).orElseThrow();
    return chunks.worldKey(resolved);
  }

  static void audit(VolmitSender sender) {
    ActionController controller = LayMonitorComponents.actions();
    if (controller == null || controller.getActions() == null) {
      LayMonitorLanguage.sendPrefixed(sender, CommandMessages.ACTION_CONTROLLER_UNAVAILABLE);
      return;
    }

    LayMonitorLanguage.sendPrefixed(sender, CommandMessages.ACTION_AUDIT_HEADER);
    controller.getActions().all().stream()
        .sorted(Comparator.comparing(Action::getId))
        .forEach(action -> {
          String localizedDescription = ConfigLocalization.description(action.getClass());
          String summary = localizedDescription.isBlank()
              ? LayMonitorLanguage.plain(CommandMessages.ACTION_NO_DESCRIPTION)
              : localizedDescription;
          String state = LayMonitorLanguage.plain(
              action.isEnabled() ? CommandMessages.STATE_ENABLED : CommandMessages.STATE_DISABLED
          );
          LayMonitorLanguage.send(
              sender,
              CommandMessages.ACTION_AUDIT_ENTRY,
              MessageArgument.untrusted("id", action.getId()),
              MessageArgument.untrusted("state", state),
              MessageArgument.untrusted("summary", summary)
          );
        });
  }

  static void purgeEntities(VolmitSender sender, int radius, String world) {
    Action<ActionPurgeEntities.Params> action = LayMonitorComponents.action(ActionPurgeEntities.ID);
    if (action == null) {
      LayMonitorLanguage.sendPrefixed(sender, CommandMessages.ACTION_CONTROLLER_UNAVAILABLE);
      return;
    }
    ActionPurgeEntities.Params params = action.getDefaultParams();

    if (!world.equals("ALL")) {
      params.withWorld(worldKey(world));
    }

    if (sender.isPlayer() && radius > 0) {
      WorldHost worlds = worldHost();
      Optional<GameLocation> location = worlds == null ? Optional.empty() : worlds.location(sender.player());
      Optional<LayMonitorWorld> playerWorld = location.flatMap((GameLocation at) -> worlds.world(at.worldId()));
      if (location.isPresent() && playerWorld.isPresent()) {
        int chunkX = ((int) Math.floor(location.get().x())) >> 4;
        int chunkZ = ((int) Math.floor(location.get().z())) >> 4;
        params.addRadius(playerWorld.get(), chunkX, chunkZ, Math.min(radius, 10));
      }
    }

    action.create(params, sender).queue();
  }

  static void trimEntitiesByAgePriority(VolmitSender sender, int maxEntities, int minAgeSeconds, String world) {
    Action<ActionTrimEntitiesByAgePriority.Params> action = LayMonitorComponents.action(ActionTrimEntitiesByAgePriority.ID);
    if (action == null) {
      LayMonitorLanguage.sendPrefixed(sender, CommandMessages.ACTION_CONTROLLER_UNAVAILABLE);
      return;
    }
    ActionTrimEntitiesByAgePriority.Params params = action.getDefaultParams()
        .setMaxTrim(Math.max(1, Math.min(maxEntities, 10_000)))
        .setMinEntityAgeTicks(Math.max(1, minAgeSeconds) * 20);

    if (!world.equals("ALL")) {
      params.withWorld(worldKey(world));
    }

    action.create(params, sender).queue();
  }

  private static WorldHost worldHost() {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    return platform == null ? null : platform.worldHost().orElse(null);
  }
}
