package art.arcane.laymonitor.api.metric;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * One metric a mod publishes to LayMonitor. The same as a Bukkit plugin's {@code LayMonitorMetric}, with the icon given as an
 * item id such as {@code minecraft:slime_ball}.
 */
public record LayMonitorModMetric(String key, LayMonitorMetricKind kind, String unit, String displayName, String icon,
                             int decimals) {
  public static final String DEFAULT_ICON = "minecraft:slime_ball";
  private static final Pattern ITEM_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

  public LayMonitorModMetric {
    Objects.requireNonNull(key, "key");
    Objects.requireNonNull(kind, "kind");
    unit = unit == null ? "" : unit.strip();
    displayName = displayName == null || displayName.isBlank() ? key : displayName.strip();
    icon = itemId(icon);
    decimals = Math.max(0, Math.min(4, decimals));
  }

  public static LayMonitorModMetric gauge(String key, String displayName, String unit) {
    return new LayMonitorModMetric(key, LayMonitorMetricKind.GAUGE, unit, displayName, DEFAULT_ICON, 0);
  }

  public static LayMonitorModMetric counter(String key, String displayName, String unit) {
    return new LayMonitorModMetric(key, LayMonitorMetricKind.COUNTER, unit, displayName, DEFAULT_ICON, 0);
  }

  public static LayMonitorModMetric rate(String key, String displayName, String unit) {
    return new LayMonitorModMetric(key, LayMonitorMetricKind.RATE, unit, displayName, DEFAULT_ICON, 1);
  }

  public static LayMonitorModMetric percent(String key, String displayName) {
    return new LayMonitorModMetric(key, LayMonitorMetricKind.PERCENT, "%", displayName, DEFAULT_ICON, 1);
  }

  public static LayMonitorModMetric millis(String key, String displayName) {
    return new LayMonitorModMetric(key, LayMonitorMetricKind.MILLIS, "ms", displayName, DEFAULT_ICON, 2);
  }

  public LayMonitorModMetric withIcon(String replacement) {
    return new LayMonitorModMetric(key, kind, unit, displayName, replacement, decimals);
  }

  public LayMonitorModMetric withDecimals(int places) {
    return new LayMonitorModMetric(key, kind, unit, displayName, icon, places);
  }

  public LayMonitorModMetric withDisplayName(String replacement) {
    return new LayMonitorModMetric(key, kind, unit, replacement, icon, decimals);
  }

  public LayMonitorModMetric withUnit(String replacement) {
    return new LayMonitorModMetric(key, kind, replacement, displayName, icon, decimals);
  }

  private static String itemId(String raw) {
    if (raw == null || raw.isBlank()) {
      return DEFAULT_ICON;
    }
    String id = raw.strip().toLowerCase(Locale.ROOT);
    if (id.indexOf(':') < 0) {
      id = "minecraft:" + id;
    }
    return ITEM_ID.matcher(id).matches() ? id : DEFAULT_ICON;
  }
}
