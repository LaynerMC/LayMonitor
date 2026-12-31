package art.arcane.laymonitor.core.integration;

import art.arcane.laymonitor.api.metric.LayMonitorModMetric;
import art.arcane.laymonitor.api.metric.LayMonitorModMetricSource;
import art.arcane.laymonitor.api.metric.internal.HostMetrics;
import art.arcane.laymonitor.api.metric.internal.MetricInstaller;
import art.arcane.laymonitor.api.metric.internal.MetricKeys;
import art.arcane.laymonitor.api.metric.internal.MetricSourceGateway;
import art.arcane.laymonitor.api.metric.internal.PublishedMetricStore;
import art.arcane.laymonitor.api.sampler.Sampler;
import art.arcane.laymonitor.api.sampler.SamplerHosts;
import art.arcane.laymonitor.core.controller.SampleController;
import art.arcane.laymonitor.platform.PlatformLog;
import art.arcane.laymonitor.platform.LayMonitorPlatform;
import art.arcane.laymonitor.platform.LayMonitorPlatforms;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

public final class ThirdPartyMetricRegistry {
  public static final long METRIC_REFRESH_MS = 60_000L;

  private final PublishedMetricStore store = new PublishedMetricStore();
  private final MetricSourceGateway gateway;
  private final Map<String, SourceState> states = new LinkedHashMap<>();
  private final Supplier<List<Registration>> registrations;

  /**
   * {@code registrations} lists every metric source the platform knows with its owning plugin or mod; it runs on the
   * server thread.
   */
  public ThirdPartyMetricRegistry(Supplier<List<Registration>> registrations) {
    this.registrations = registrations;
    this.gateway = new MetricSourceGateway(
        MetricSourceGateway.DEFAULT_FAULT_LIMIT,
        MetricSourceGateway.DEFAULT_SLOW_SOURCE_MILLIS,
        ThirdPartyMetricRegistry::verbose);
  }

  public PublishedMetricStore store() {
    return store;
  }

  public MetricSourceGateway gateway() {
    return gateway;
  }

  public void install() {
    MetricInstaller.install(store);
    HostMetrics.install();
  }

  public void uninstall() {
    for (SourceState state : new ArrayList<>(states.values())) {
      retireSamplers(state);
    }

    states.clear();
    store.clear();
    MetricInstaller.uninstall(store);
    HostMetrics.uninstall();
  }

  public int reconcile(long now) {
    Map<String, LayMonitorModMetricSource> discovered = new LinkedHashMap<>();
    Map<String, String> owners = new LinkedHashMap<>();

    for (Registration registration : registrations()) {
      if (registration == null || registration.source() == null || registration.owner() == null) {
        continue;
      }

      String owner = registration.owner();
      String sourceId = gateway.sourceIdOf(registration.source(), owner);

      if (sourceId.isEmpty() || discovered.containsKey(sourceId)) {
        continue;
      }

      discovered.put(sourceId, registration.source());
      owners.put(sourceId, owner);
    }

    for (String goneSourceId : new LinkedHashSet<>(states.keySet())) {
      if (!discovered.containsKey(goneSourceId)) {
        SourceState state = states.remove(goneSourceId);
        retireSamplers(state);
        store.withdrawSource(goneSourceId);
        verbose(() -> "[metric] source " + goneSourceId + " withdrawn");
      }
    }

    for (Map.Entry<String, LayMonitorModMetricSource> entry : discovered.entrySet()) {
      String sourceId = entry.getKey();
      SourceState state = states.get(sourceId);
      boolean fresh = state == null;

      if (!fresh && state.source.equals(entry.getValue()) && now - state.declaredAtMs < METRIC_REFRESH_MS) {
        continue;
      }

      List<LayMonitorModMetric> declared = gateway.declarationOf(entry.getValue(), sourceId, owners.get(sourceId));

      if (declared == null) {
        continue;
      }

      List<LayMonitorModMetric> accepted = store.declare(sourceId, declared);

      if (state == null) {
        state = new SourceState(sourceId);
        states.put(sourceId, state);
      }

      state.source = entry.getValue();
      state.declaredAtMs = now;
      syncSamplers(state, accepted);

      if (fresh) {
        verbose(() -> "[metric] source " + sourceId + " from " + owners.get(sourceId)
            + " declared " + accepted.size() + "/" + declared.size() + " metrics");
      }
    }

    return states.size();
  }

  private List<Registration> registrations() {
    try {
      List<Registration> found = registrations.get();
      return found == null ? List.of() : found;
    } catch (Throwable e) {
      PlatformLog.warn("[metric] source discovery failed: " + e.getClass().getSimpleName()
          + (e.getMessage() == null ? "" : " - " + e.getMessage()), e);
      return List.of();
    }
  }

  private void syncSamplers(SourceState state, List<LayMonitorModMetric> accepted) {
    SampleController controller = SamplerHosts.sampleController();

    if (controller == null) {
      return;
    }

    Set<String> wanted = new LinkedHashSet<>();

    for (LayMonitorModMetric metric : accepted) {
      String samplerId = MetricKeys.samplerIdFor(metric.key());

      if (samplerId.isEmpty()) {
        continue;
      }

      wanted.add(samplerId);

      if (state.samplerIds.contains(samplerId)) {
        Sampler current = controller.getSampler(samplerId);
        if (current instanceof PublishedMetricSampler publishedMetricSampler) {
          publishedMetricSampler.updateMetric(metric);
          continue;
        }

        state.samplerIds.remove(samplerId);
        if (current != null) {
          PlatformLog.warn("[metric] sampler id " + samplerId + " for " + metric.key() + " is already taken; skipping");
          continue;
        }
      }

      Sampler existing = controller.getSampler(samplerId);

      if (existing != null) {
        PlatformLog.warn("[metric] sampler id " + samplerId + " for " + metric.key() + " is already taken; skipping");
        continue;
      }

      if (controller.registerSampler(new PublishedMetricSampler(samplerId, metric, store))) {
        state.samplerIds.add(samplerId);
      }
    }

    for (String samplerId : new ArrayList<>(state.samplerIds)) {
      if (!wanted.contains(samplerId)) {
        controller.unregisterSampler(samplerId);
        state.samplerIds.remove(samplerId);
      }
    }
  }

  private void retireSamplers(SourceState state) {
    if (state == null) {
      return;
    }

    SampleController controller = SamplerHosts.sampleController();

    if (controller != null) {
      for (String samplerId : state.samplerIds) {
        controller.unregisterSampler(samplerId);
      }
    }

    state.samplerIds.clear();
  }

  private static void verbose(String message) {
    verbose(() -> message);
  }

  private static void verbose(Supplier<String> message) {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    if (platform != null) {
      platform.verbose(message);
    }
  }

  public record Registration(LayMonitorModMetricSource source, String owner) {
  }

  private static final class SourceState {
    private final String sourceId;
    private final Set<String> samplerIds = new LinkedHashSet<>();
    private LayMonitorModMetricSource source;
    private long declaredAtMs;

    private SourceState(String sourceId) {
      this.sourceId = sourceId;
    }
  }
}
