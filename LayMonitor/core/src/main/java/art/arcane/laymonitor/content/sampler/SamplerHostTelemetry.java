package art.arcane.laymonitor.content.sampler;

import art.arcane.laymonitor.api.sampler.SamplerHosts;
import art.arcane.laymonitor.core.telemetry.HostTelemetrySnapshot;
import art.arcane.laymonitor.platform.RuntimeStatsHost;

final class SamplerHostTelemetry {
  private SamplerHostTelemetry() {
  }

  static HostTelemetrySnapshot current() {
    return SamplerHosts.runtime().map(RuntimeStatsHost::hostTelemetry).orElseGet(HostTelemetrySnapshot::empty);
  }
}
