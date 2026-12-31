package art.arcane.laymonitor.mod;

import art.arcane.laymonitor.api.metric.internal.PublishedMetricStore;
import art.arcane.laymonitor.api.protect.internal.ModProtectionEngine;
import art.arcane.laymonitor.core.integration.ModApiRegistrations;
import art.arcane.laymonitor.core.integration.ThirdPartyMetricRegistry;
import art.arcane.laymonitor.core.pluginapi.PluginApiPacks;
import art.arcane.laymonitor.platform.PlatformLog;

import java.io.File;

/**
 * LayMonitor's public API on a mod server: metric sources and protection providers registered through
 * {@code LayMonitorModApi}, {@code LayMonitorMetrics} publishing and host reads, {@code LayMonitorModProtection}, and the mod API
 * pack catalog behind {@code /laymonitor plugin-api}.
 */
final class ModPluginApis {
    private static final int TICK_INTERVAL = 20;
    private static final int PROTECTION_REFRESH_SECONDS = 5;
    private volatile PluginApiPacks packs;
    private volatile ThirdPartyMetricRegistry metrics;
    private volatile ModProtectionEngine protection;

    void start(ModLayMonitorPlatform platform, File dataFolder, ModTicks ticks) {
        ThirdPartyMetricRegistry registry = new ThirdPartyMetricRegistry(ModApiRegistrations::metricSources);
        registry.install();
        metrics = registry;
        ModProtectionEngine engine = new ModProtectionEngine(new ModProtectionEntities(), PlatformLog::warn);
        engine.reconcile(ModApiRegistrations.protectionProviders());
        engine.install();
        protection = engine;
        PluginApiPacks started = new PluginApiPacks(new ModPluginApiHost(platform::integrations));
        started.start(dataFolder.toPath());
        packs = started;
        int[] countdown = {TICK_INTERVAL};
        int[] seconds = {0};
        ticks.every(() -> {
            if (--countdown[0] > 0) {
                return;
            }
            countdown[0] = TICK_INTERVAL;
            long now = System.currentTimeMillis();
            registry.reconcile(now);
            if (++seconds[0] % PROTECTION_REFRESH_SECONDS == 0) {
                engine.reconcile(ModApiRegistrations.protectionProviders());
            }
            started.tick();
        });
        registry.reconcile(System.currentTimeMillis());
        started.requestReload();
    }

    PublishedMetricStore publishedStore() {
        ThirdPartyMetricRegistry current = metrics;
        return current == null ? null : current.store();
    }

    void stop() {
        PluginApiPacks currentPacks = packs;
        ThirdPartyMetricRegistry currentMetrics = metrics;
        ModProtectionEngine currentProtection = protection;
        packs = null;
        metrics = null;
        protection = null;
        if (currentPacks != null) {
            currentPacks.stop();
        }
        if (currentMetrics != null) {
            currentMetrics.uninstall();
        }
        if (currentProtection != null) {
            currentProtection.uninstall();
        }
    }
}
