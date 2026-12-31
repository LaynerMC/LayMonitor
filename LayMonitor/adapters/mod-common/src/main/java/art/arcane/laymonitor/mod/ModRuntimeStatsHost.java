package art.arcane.laymonitor.mod;

import art.arcane.laymonitor.content.feature.FeatureExplosionPacketBatching;
import art.arcane.laymonitor.content.feature.FeatureLazyGravity;
import art.arcane.laymonitor.core.controller.LayMonitorComponents;
import art.arcane.laymonitor.core.telemetry.HostTelemetrySnapshot;
import art.arcane.laymonitor.core.telemetry.RuntimeTelemetry;
import art.arcane.laymonitor.platform.EventMeasurement;
import art.arcane.laymonitor.platform.RuntimeStatsHost;

import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Event time is per-mod cost and chunk cost comes from the chunk samples. LayMonitor's async ticker has no work on mod servers.
 */
final class ModRuntimeStatsHost implements RuntimeStatsHost {
    private final RuntimeTelemetry telemetry;
    private final ModChunkSamples chunks;
    private final EventMeasurement ownerCost;

    ModRuntimeStatsHost(RuntimeTelemetry telemetry, ModChunkSamples chunks, EventMeasurement ownerCost) {
        this.telemetry = telemetry;
        this.chunks = chunks;
        this.ownerCost = ownerCost;
    }

    @Override
    public double laymonitorAsyncTickTimeMs() {
        return 0D;
    }

    @Override
    public double laymonitorSyncTickTimeMs() {
        return telemetry.jobs().getUsage().getAverage();
    }

    @Override
    public double jobOverBudgetMs() {
        return telemetry.jobs().getOverBudget();
    }

    @Override
    public double jobQueuedComputeTimeMs() {
        return telemetry.jobs().getQueuedComputeTime();
    }

    @Override
    public int jobQueueSize() {
        return telemetry.jobs().getQueueSize();
    }

    @Override
    public HostTelemetrySnapshot hostTelemetry() {
        return telemetry.host().snapshot();
    }

    @Override
    public Optional<EventMeasurement> eventMeasurement() {
        return Optional.of(ownerCost);
    }

    @Override
    public Optional<CostShares> costShares() {
        return Optional.of(chunks.costShares());
    }

    @Override
    public OptionalDouble readAndResetFeatureCounter(FeatureCounter counter) {
        if (counter == FeatureCounter.EXPLOSIONS || counter == FeatureCounter.EXPLOSION_CLUSTERS) {
            FeatureExplosionPacketBatching feature = LayMonitorComponents.feature(FeatureExplosionPacketBatching.class);
            if (feature == null) {
                return OptionalDouble.empty();
            }
            return OptionalDouble.of(counter == FeatureCounter.EXPLOSIONS ? feature.readAndResetExplosions() : feature.readAndResetClusters());
        }
        if (counter == FeatureCounter.LAZY_GRAVITY_PROJECTED_SKIPPED_TICKS) {
            FeatureLazyGravity feature = LayMonitorComponents.feature(FeatureLazyGravity.class);
            return feature == null ? OptionalDouble.empty() : OptionalDouble.of(feature.readAndResetProjectedSkippedTicks());
        }
        return OptionalDouble.empty();
    }
}
