package art.arcane.laymonitor.content.sampler;

import art.arcane.laymonitor.api.sampler.SamplerHosts;
import art.arcane.laymonitor.platform.TickStatsHost;
import art.arcane.laymonitor.platform.timing.SaveTimings;

import java.util.Optional;

/**
 * The platform's save timings, for the samplers that only register where saves can be timed.
 */
final class SaveTimingSource {
  private SaveTimingSource() {
  }

  static Optional<SaveTimings> timings() {
    return SamplerHosts.ticks().flatMap(TickStatsHost::saveTimings);
  }
}
