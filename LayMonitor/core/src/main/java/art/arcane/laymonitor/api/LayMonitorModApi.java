package art.arcane.laymonitor.api;

import art.arcane.laymonitor.api.metric.LayMonitorModMetricSource;
import art.arcane.laymonitor.api.protect.LayMonitorModProtectionProvider;
import art.arcane.laymonitor.core.integration.ModApiRegistrations;

/**
 * Where mods register with LayMonitor, the counterpart of Bukkit's ServicesManager registrations. Registrations may be made
 * before or after LayMonitor starts and survive a LayMonitor restart; pass the calling mod's id as {@code modId}. Publish metric
 * values with {@code LayMonitorMetrics.publish} and protect single entities with {@code LayMonitorModProtection}.
 */
public final class LayMonitorModApi {
  private LayMonitorModApi() {
  }

  public static boolean registerMetricSource(String modId, LayMonitorModMetricSource source) {
    return ModApiRegistrations.addMetricSource(modId, source);
  }

  public static boolean unregisterMetricSource(LayMonitorModMetricSource source) {
    return ModApiRegistrations.removeMetricSource(source);
  }

  public static boolean registerProtectionProvider(String modId, LayMonitorModProtectionProvider provider) {
    return ModApiRegistrations.addProtectionProvider(modId, provider);
  }

  public static boolean unregisterProtectionProvider(LayMonitorModProtectionProvider provider) {
    return ModApiRegistrations.removeProtectionProvider(provider);
  }
}
