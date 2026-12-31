package art.arcane.laymonitor.core.integration;

import art.arcane.laymonitor.api.metric.LayMonitorMetric;
import art.arcane.laymonitor.api.metric.LayMonitorMetricSource;
import art.arcane.laymonitor.api.metric.LayMonitorModMetric;
import art.arcane.laymonitor.api.metric.LayMonitorModMetricSource;
import art.arcane.laymonitor.util.project.registry.ItemIcons;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Bukkit plugins' {@link LayMonitorMetricSource} services, as the platform-free registry reads them. */
public final class BukkitMetricSources {
  private BukkitMetricSources() {
  }

  public static List<ThirdPartyMetricRegistry.Registration> registrations() {
    Collection<RegisteredServiceProvider<LayMonitorMetricSource>> found =
        Bukkit.getServicesManager().getRegistrations(LayMonitorMetricSource.class);
    if (found == null) {
      return List.of();
    }
    List<ThirdPartyMetricRegistry.Registration> registrations = new ArrayList<>();
    for (RegisteredServiceProvider<LayMonitorMetricSource> registration : found) {
      if (registration == null
          || registration.getProvider() == null
          || registration.getPlugin() == null
          || !registration.getPlugin().isEnabled()) {
        continue;
      }
      registrations.add(new ThirdPartyMetricRegistry.Registration(
          adapt(registration.getProvider()), registration.getPlugin().getName()));
    }
    return registrations;
  }

  public static LayMonitorModMetricSource adapt(LayMonitorMetricSource source) {
    return new Adapted(source);
  }

  public static LayMonitorModMetric toCore(LayMonitorMetric metric) {
    return new LayMonitorModMetric(metric.key(), metric.kind(), metric.unit(), metric.displayName(),
        ItemIcons.id(metric.icon()), metric.decimals());
  }

  private record Adapted(LayMonitorMetricSource source) implements LayMonitorModMetricSource {
    @Override
    public String sourceId() {
      return source.sourceId();
    }

    @Override
    public List<LayMonitorModMetric> metrics() {
      List<LayMonitorMetric> metrics = source.metrics();
      if (metrics == null) {
        return null;
      }
      List<LayMonitorModMetric> converted = new ArrayList<>(metrics.size());
      for (LayMonitorMetric metric : metrics) {
        converted.add(metric == null ? null : toCore(metric));
      }
      return converted;
    }

    @Override
    public boolean equals(Object other) {
      return other instanceof Adapted adapted && adapted.source == source;
    }

    @Override
    public int hashCode() {
      return System.identityHashCode(source);
    }
  }
}
