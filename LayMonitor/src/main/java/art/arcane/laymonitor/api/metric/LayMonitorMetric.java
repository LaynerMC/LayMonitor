package art.arcane.laymonitor.api.metric;

import org.bukkit.Material;

import java.util.Objects;

public record LayMonitorMetric(String key, LayMonitorMetricKind kind, String unit, String displayName, Material icon,
                          int decimals) {
  public LayMonitorMetric {
    Objects.requireNonNull(key, "key");
    Objects.requireNonNull(kind, "kind");
    unit = unit == null ? "" : unit.strip();
    displayName = displayName == null || displayName.isBlank() ? key : displayName.strip();
    icon = icon == null ? Material.SLIME_BALL : icon;
    decimals = Math.max(0, Math.min(4, decimals));
  }

  public static LayMonitorMetric gauge(String key, String displayName, String unit) {
    return new LayMonitorMetric(key, LayMonitorMetricKind.GAUGE, unit, displayName, Material.SLIME_BALL, 0);
  }

  public static LayMonitorMetric counter(String key, String displayName, String unit) {
    return new LayMonitorMetric(key, LayMonitorMetricKind.COUNTER, unit, displayName, Material.SLIME_BALL, 0);
  }

  public static LayMonitorMetric rate(String key, String displayName, String unit) {
    return new LayMonitorMetric(key, LayMonitorMetricKind.RATE, unit, displayName, Material.SLIME_BALL, 1);
  }

  public static LayMonitorMetric percent(String key, String displayName) {
    return new LayMonitorMetric(key, LayMonitorMetricKind.PERCENT, "%", displayName, Material.SLIME_BALL, 1);
  }

  public static LayMonitorMetric millis(String key, String displayName) {
    return new LayMonitorMetric(key, LayMonitorMetricKind.MILLIS, "ms", displayName, Material.SLIME_BALL, 2);
  }

  public LayMonitorMetric withIcon(Material replacement) {
    return new LayMonitorMetric(key, kind, unit, displayName, replacement, decimals);
  }

  public LayMonitorMetric withDecimals(int places) {
    return new LayMonitorMetric(key, kind, unit, displayName, icon, places);
  }

  public LayMonitorMetric withDisplayName(String replacement) {
    return new LayMonitorMetric(key, kind, unit, replacement, icon, decimals);
  }

  public LayMonitorMetric withUnit(String replacement) {
    return new LayMonitorMetric(key, kind, replacement, displayName, icon, decimals);
  }
}
