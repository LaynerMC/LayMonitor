/*
 *  Copyright (c) 2016-2025 Arcane Arts (Volmit Software)
 *
 *  This program is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  This program is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package art.arcane.laymonitor;

import art.arcane.laymonitor.api.action.Action;
import art.arcane.laymonitor.api.event.layer.ServerTickEvent;
import art.arcane.laymonitor.api.feature.Feature;
import art.arcane.laymonitor.api.monitor.MonitoringSettings;
import art.arcane.laymonitor.api.sampler.Sampler;
import art.arcane.laymonitor.api.tweak.Tweak;
import art.arcane.laymonitor.content.PAPI.LayMonitorPlaceholders;
import art.arcane.laymonitor.content.sampler.SamplerAdaptAbilityOps;
import art.arcane.laymonitor.core.NMS;
import art.arcane.laymonitor.core.bridge.BytecodeAgent;
import art.arcane.laymonitor.core.bridge.NmsBridgeRegistry;
import art.arcane.laymonitor.core.controller.ActionController;
import art.arcane.laymonitor.core.controller.EntityController;
import art.arcane.laymonitor.core.controller.FeatureController;
import art.arcane.laymonitor.core.controller.JobController;
import art.arcane.laymonitor.core.controller.NearbyPlayerIndexController;
import art.arcane.laymonitor.core.controller.PdcWriteBatcher;
import art.arcane.laymonitor.core.controller.PlayerController;
import art.arcane.laymonitor.core.controller.SampleController;
import art.arcane.laymonitor.core.controller.TweakController;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.model.PlayerSettings;
import art.arcane.laymonitor.model.LayMonitorConfiguration;
import art.arcane.laymonitor.platform.LayMonitorPlatforms;
import art.arcane.laymonitor.platform.bukkit.BukkitLanguage;
import art.arcane.laymonitor.platform.bukkit.BukkitLayMonitorPlatform;
import art.arcane.laymonitor.platform.bukkit.BukkitSamplerEventBridge;
import art.arcane.laymonitor.util.common.plugin.SplashScreen;
import art.arcane.laymonitor.util.common.scheduling.J;
import art.arcane.laymonitor.util.common.scheduling.LayMonitorExecutors;
import art.arcane.laymonitor.util.common.scheduling.Ticker;
import art.arcane.laymonitor.util.plugin.IController;
import art.arcane.laymonitor.util.project.config.ConfigFileSupport;
import art.arcane.laymonitor.util.project.registry.Registry;
import art.arcane.laymonitor.util.project.world.EntityKiller;
import art.arcane.volmlib.nativelib.monitor.NativeMonitor;
import art.arcane.volmlib.nativelib.monitor.NativeWorldAccess;
import art.arcane.volmlib.util.diagnostics.BukkitDebugDump;
import art.arcane.volmlib.util.diagnostics.DebugDumpContributor;
import art.arcane.volmlib.util.director.help.DirectorMiniMenu;
import art.arcane.volmlib.util.format.Form;
import art.arcane.volmlib.util.hud.HudActionBar;
import art.arcane.volmlib.util.hud.HudTitleService;
import art.arcane.volmlib.util.plugin.ComponentText;
import art.arcane.volmlib.util.scheduling.PrecisionStopwatch;
import art.arcane.volmlib.util.update.BukkitUpdateService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Startup, shutdown and runtime state of {@link LayMonitor}. The packed jar keeps every class the plugin class names
 * outside its compressed payload, so the work lives here.
 */
final class LayMonitorLifecycle {
  // bstats.org plugin id
  private static final int BSTATS_PLUGIN_ID = 24219;
  private static final Set<String> PENDING_LANGUAGE_INSTALLS = ConcurrentHashMap.newKeySet();
  private final LayMonitor plugin;
  private final AtomicBoolean alreadyDrained = new AtomicBoolean(false);
  private final Object runtimeSettingsLock = new Object();
  private final Object runtimeSettingsSubmissionLock = new Object();
  private final List<Runnable> startupTasks = new CopyOnWriteArrayList<>();
  private final List<Runnable> prejobs = new CopyOnWriteArrayList<>();
  private volatile RuntimeSettings runtimeSettings;
  private volatile boolean updateNotificationsEnabled;
  private BukkitUpdateService updates;
  private Registry<IController> controllerRegistry;
  private NmsBridgeRegistry bridgeRegistry;
  private volatile boolean shutdownDrained = true;
  private volatile LayMonitorPlaceholders papiExpansion;
  // LayMonitorMetrics owns all bstats types; never reference them from this class (slimjar link trap)
  private LayMonitorMetrics metrics;
  private BukkitDebugDump debugDump;
  private volatile boolean monitoringOnly;
  private volatile boolean ready;

  LayMonitorLifecycle(LayMonitor plugin) {
    this.plugin = plugin;
  }

  static boolean hasNearbyPlayer(Location l, double blocks) {
    if (l == null || l.getWorld() == null || blocks <= 0) {
      return false;
    }

    NearbyPlayerIndexController controller = LayMonitor.controller(NearbyPlayerIndexController.class);
    if (controller != null) {
      return controller.hasNearbyPlayer(l, blocks);
    }

    if (J.isFoliaThreading() && !J.isOwnedByCurrentRegion(l)) {
      return false;
    }

    double radiusSquared = blocks * blocks;
    double lx = l.getX();
    double ly = l.getY();
    double lz = l.getZ();

    for (Player player : l.getWorld().getPlayers()) {
      Location playerLocation = player.getLocation();
      double dx = playerLocation.getX() - lx;
      if (dx > blocks || dx < -blocks) {
        continue;
      }

      double dy = playerLocation.getY() - ly;
      if (dy > blocks || dy < -blocks) {
        continue;
      }

      double dz = playerLocation.getZ() - lz;
      if (dz > blocks || dz < -blocks) {
        continue;
      }

      if ((dx * dx) + (dy * dy) + (dz * dz) <= radiusSquared) {
        return true;
      }
    }

    return false;
  }

  static void kill(Entity e, int delay) {
    new EntityKiller(e, delay);
  }

  static <T extends Action<?>> T action(Class<T> c) {
    return LayMonitor.controller(ActionController.class).getActions().get(c);
  }

  static <T extends Sampler> T sampler(Class<T> c) {
    return LayMonitor.controller(SampleController.class).getSamplers().get(c);
  }

  static <T extends Tweak> T tweak(Class<T> c) {
    return LayMonitor.controller(TweakController.class).getTweaks().get(c);
  }

  static <T extends Feature> T feature(Class<T> c) {
    return LayMonitor.controller(FeatureController.class).getFeatures().get(c);
  }

  @SuppressWarnings("unchecked")
  static <T extends Action<?>> T action(String c) {
    return (T) LayMonitor.controller(ActionController.class).getActions().get(c);
  }

  @SuppressWarnings("unchecked")
  static <T extends Sampler> T sampler(String c) {
    SampleController sampleController = LayMonitor.controller(SampleController.class);
    if (sampleController == null || sampleController.getSamplers() == null) {
      return null;
    }
    return (T) sampleController.getSamplers().get(c);
  }

  @SuppressWarnings("unchecked")
  static <T extends Tweak> T tweak(String c) {
    return (T) LayMonitor.controller(TweakController.class).getTweaks().get(c);
  }

  @SuppressWarnings("unchecked")
  static <T extends Feature> T feature(String c) {
    return (T) LayMonitor.controller(FeatureController.class).getFeatures().get(c);
  }

  Registry<IController> controllerRegistry() {
    return controllerRegistry;
  }

  NmsBridgeRegistry bridgeRegistry() {
    return bridgeRegistry;
  }

  List<Runnable> startupTasks() {
    return startupTasks;
  }

  List<Runnable> prejobs() {
    return prejobs;
  }

  boolean ready() {
    return ready;
  }

  boolean monitoringOnly() {
    return monitoringOnly;
  }

  boolean shutdownDrained() {
    return shutdownDrained;
  }

  void requestDebugDump(CommandSender sender, boolean upload) {
    debugDump.request(sender, upload);
  }

  private DebugDumpContributor.Report captureDebugState() {
    String state = "Ready: " + ready + "\nMonitoring only: " + monitoringOnly + "\nReported errors: " + LayMonitor.reportedErrorCount()
        + "\nLanguage: " + LayMonitorLanguage.activeLocale() + "\nLanguage source: " + LayMonitorLanguage.sourceState();
    return () -> state;
  }

  void start() {
    LayMonitorPlatforms.bind(BukkitLayMonitorPlatform.instance());
    MonitoringSettings.bind(() -> LayMonitorConfiguration.get().getMonitoring());
    SamplerAdaptAbilityOps.bindMetricKey(LayMonitorConfiguration::adaptAbilityOpsMetricKey);
    PlayerSettings.bind((UUID player) -> plugin.getDataFile("player-settings", player + ".json"));
    BukkitSamplerEventBridge.install();
    LayMonitor.closeAudienceProvider();
    alreadyDrained.set(false);
    shutdownDrained = true;
    PrecisionStopwatch psw = PrecisionStopwatch.start();
    LayMonitorConfiguration.get();
    BukkitLanguage.initialize();
    updateNotificationsEnabled = LayMonitorConfiguration.get().isUpdateNotifications();
    updates = BukkitUpdateService.register(plugin, new BukkitUpdateService.Options(
        "LaynerMC", "LayMonitor", "laymonitor.update", () -> updateNotificationsEnabled));
    debugDump = BukkitDebugDump.create(plugin, new BukkitDebugDump.Options(
        () -> true,
        this::captureDebugState,
        new BukkitDebugDump.Presentation(
            "/laymonitor debug dump", "/laymonitor", new DirectorMiniMenu.Theme("#1b64a8", "#14B8A6", "#123f6b", "#1b64a8", "#b8e9e3", "#ff6666", "#a7c9d8", "#818a89"),
            (key, arguments) -> ComponentText.literal(LayMonitorLanguage.directorResolver().resolve(key, arguments)))
    ));
    startupTasks.clear();
    prejobs.clear();
    LayMonitor.executors = LayMonitorExecutors.create();
    LayMonitor.ticker = new Ticker(LayMonitor.executors.tickPool());
    LayMonitor.ticker.start();
    LayMonitor.hudBar = new HudActionBar(plugin);
    LayMonitor.hudTitles = new HudTitleService(plugin);
    bridgeRegistry = new NmsBridgeRegistry();
    bridgeRegistry.register(NativeMonitor.class);
    bridgeRegistry.register(NativeWorldAccess.class);
    NMS.reset();
    attachConfiguredBytecodeAgent(LayMonitorConfiguration.get().isUnsafeBytecode());
    controllerRegistry = new Registry<>(IController.class, "art.arcane.laymonitor.core.controller");

    for (Runnable i : startupTasks) {
      i.run();
    }

    startupTasks.clear();
    ServerTickEvent serverTick = new ServerTickEvent();
    LayMonitor.controller(JobController.class).setTickListener(() -> Bukkit.getPluginManager().callEvent(serverTick));

    for (IController i : controllerRegistry.all()) {
      i.start();
    }

    for (Runnable i : startupTasks) {
      i.run();
    }

    startupTasks.clear();

    LayMonitor.info(SplashScreen.splash);

    for (IController i : controllerRegistry.all()) {
      i.postStart();

      if (i instanceof Listener l) {
        plugin.registerListener(l);
      }
    }

    ready = true;
    bridgeRegistry.warnUnavailable(LayMonitor::warn);

    for (Runnable i : prejobs) {
      LayMonitor.controller(JobController.class).queue(i);
    }

    ConfigFileSupport.flushCreatedConfigSummary();
    LayMonitor.info("LayMonitor Started in " + Form.duration(psw.getMilliseconds(), 0));
    registerPapiExpansion();
    refreshRuntimeSettings(LayMonitorConfiguration.get());
    LayMonitorLanguage.startUpstreamCheck();
    requestConfiguredLanguage();
  }

  void requestLanguageInstall(String locale) {
    if (!PENDING_LANGUAGE_INSTALLS.add(locale)) {
      return;
    }
    LayMonitorLanguage.requestInstall(locale).whenComplete((content, failure) -> {
      PENDING_LANGUAGE_INSTALLS.remove(locale);
      if (failure != null) {
        LayMonitor.warn("Unable to install LayMonitor language " + locale + "; " + LayMonitorLanguage.activeLocale()
            + " remains active", failure);
        return;
      }
      if (!plugin.isEnabled() || !locale.equalsIgnoreCase(LayMonitorConfiguration.get().getLanguage())) {
        return;
      }
      J.s(LayMonitorLanguage::reload);
    });
  }

  private void requestConfiguredLanguage() {
    String locale = LayMonitorConfiguration.get().getLanguage();
    if (LayMonitorLanguage.needsInstall(locale)) {
      requestLanguageInstall(locale);
    }
  }

  void refreshRuntimeSettings(LayMonitorConfiguration configuration) {
    synchronized (runtimeSettingsSubmissionLock) {
      LayMonitorExecutors runtime = LayMonitor.executors;
      if (!ready || runtime == null || runtime.isClosed()) {
        return;
      }
      runtimeSettings = new RuntimeSettings(configuration.isMetrics(), configuration.isUnsafeBytecode(),
          configuration.isUpdateNotifications());
      runtime.asyncPool().execute(() -> applyRuntimeSettings(runtime));
    }
  }

  private void applyRuntimeSettings(LayMonitorExecutors runtime) {
    synchronized (runtimeSettingsLock) {
      if (!ready || runtime != LayMonitor.executors) {
        return;
      }
      RuntimeSettings settings = runtimeSettings;
      updateNotificationsEnabled = settings.updateNotifications();
      if (updates != null) {
        updates.reconfigure();
      }
      try {
        setupMetrics(settings.metrics());
      } catch (Throwable failure) {
        LayMonitor.reportError("Could not apply LayMonitor's usage metrics setting", failure);
      }
      attachConfiguredBytecodeAgent(settings.unsafeBytecode());
    }
  }

  private void setupMetrics(boolean enabled) {
    if (!enabled) {
      stopMetrics();
      return;
    }
    if (metrics == null) {
      metrics = LayMonitorMetrics.start(plugin, BSTATS_PLUGIN_ID);
      LayMonitor.verbose("LayMonitor usage metrics started.");
    }
  }

  private void stopMetrics() {
    if (metrics != null) {
      metrics.shutdown();
      metrics = null;
      LayMonitor.verbose("LayMonitor usage metrics stopped.");
    }
  }

  private void attachConfiguredBytecodeAgent(boolean enabled) {
    if (enabled && !BytecodeAgent.isInstalled()) {
      BytecodeAgent.install();
    }
  }

  private void registerPapiExpansion() {
    if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
      return;
    }

    LayMonitorPlaceholders placeholders = new LayMonitorPlaceholders(plugin.getLogger());

    if (placeholders.start()) {
      papiExpansion = placeholders;
    }
  }

  private void unregisterPapiExpansion() {
    LayMonitorPlaceholders placeholders = papiExpansion;

    if (placeholders == null) {
      return;
    }

    papiExpansion = null;
    placeholders.stop();
  }

  void stop() {
    if (!alreadyDrained.compareAndSet(false, true)) {
      return;
    }
    boolean drained = true;
    synchronized (runtimeSettingsSubmissionLock) {
      ready = false;
    }
    unregisterPapiExpansion();
    if (debugDump != null) {
      debugDump.close();
      debugDump = null;
    }
    BukkitLanguage.close();
    PENDING_LANGUAGE_INSTALLS.clear();
    LayMonitor.closeAudienceProvider();
    synchronized (runtimeSettingsLock) {
      if (updates != null) {
        updates.close();
        updates = null;
      }
      stopMetrics();
    }
    if (LayMonitor.ticker != null) {
      drained = LayMonitor.ticker.close();
    }
    if (controllerRegistry != null) {
      Set<IController> stopped = Collections.newSetFromMap(new IdentityHashMap<>());
      drained &= stopController(FeatureController.class, stopped);
      drained &= stopController(TweakController.class, stopped);
      drained &= stopController(ActionController.class, stopped);
      drained &= stopController(EntityController.class, stopped);
      drained &= stopController(PdcWriteBatcher.class, stopped);
      drained &= stopController(PlayerController.class, stopped);
      for (IController controller : controllerRegistry.all()) {
        if (controller == null || !stopped.add(controller)) {
          continue;
        }

        try {
          controller.stop();
        } catch (Throwable throwable) {
          drained = false;
          LayMonitor.reportError(throwable);
        }
      }
    }
    shutdownDrained = drained;
    if (bridgeRegistry != null) {
      bridgeRegistry.clear();
      bridgeRegistry = null;
    }
    if (LayMonitor.hudBar != null) {
      LayMonitor.hudBar.shutdown();
      LayMonitor.hudBar = null;
    }
    if (LayMonitor.hudTitles != null) {
      LayMonitor.hudTitles.shutdown();
      LayMonitor.hudTitles = null;
    }
    if (LayMonitor.executors != null) {
      LayMonitor.executors.close();
      LayMonitor.executors = null;
    }
    LayMonitor.closeAudienceProvider();
    BukkitSamplerEventBridge.uninstall();
    MonitoringSettings.bind(null);
    SamplerAdaptAbilityOps.bindMetricKey(null);
    LayMonitorPlatforms.unbind();
  }

  private boolean stopController(Class<? extends IController> type, Set<IController> stopped) {
    IController controller = controllerRegistry.get(type);
    if (controller == null || !stopped.add(controller)) {
      return true;
    }

    try {
      controller.stop();
      return true;
    } catch (Throwable throwable) {
      LayMonitor.reportError(throwable);
      return false;
    }
  }

  void setMonitoringOnly(boolean monitoringOnly) {
    this.monitoringOnly = monitoringOnly;

    FeatureController featureController = LayMonitor.controller(FeatureController.class);
    if (featureController != null) {
      featureController.reconcileRuntimeMode();
    }

    TweakController tweakController = LayMonitor.controller(TweakController.class);
    if (tweakController != null) {
      tweakController.reconcileRuntimeMode();
    }
  }

  private record RuntimeSettings(boolean metrics, boolean unsafeBytecode, boolean updateNotifications) {
  }
}
