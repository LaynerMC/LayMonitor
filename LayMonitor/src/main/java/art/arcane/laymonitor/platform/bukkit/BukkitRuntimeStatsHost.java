package art.arcane.laymonitor.platform.bukkit;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.content.feature.FeatureCropFastForward;
import art.arcane.laymonitor.content.feature.FeatureExplosionPacketBatching;
import art.arcane.laymonitor.content.feature.FeatureHopperChainCoalescing;
import art.arcane.laymonitor.content.feature.FeatureLazyGravity;
import art.arcane.laymonitor.content.feature.FeatureSpawnerLightCache;
import art.arcane.laymonitor.core.controller.EventController;
import art.arcane.laymonitor.core.controller.JobController;
import art.arcane.laymonitor.core.controller.ObserverController;
import art.arcane.laymonitor.core.controller.PdcWriteBatcher;
import art.arcane.laymonitor.core.controller.TelemetryController;
import art.arcane.laymonitor.core.telemetry.HostTelemetrySnapshot;
import art.arcane.laymonitor.model.CostSnapshot;
import art.arcane.laymonitor.platform.EventMeasurement;
import art.arcane.laymonitor.platform.RuntimeStatsHost;

import java.util.Optional;
import java.util.OptionalDouble;

final class BukkitRuntimeStatsHost implements RuntimeStatsHost {
  @Override
  public double laymonitorAsyncTickTimeMs() {
    return LayMonitor.ticker.getTickTime();
  }

  @Override
  public double laymonitorSyncTickTimeMs() {
    return LayMonitor.controller(JobController.class).getUsage().getAverage();
  }

  @Override
  public double jobOverBudgetMs() {
    return LayMonitor.controller(JobController.class).getOverBudget();
  }

  @Override
  public double jobQueuedComputeTimeMs() {
    return LayMonitor.controller(JobController.class).getQueuedComputeTime();
  }

  @Override
  public int jobQueueSize() {
    return LayMonitor.controller(JobController.class).getQueueSize();
  }

  @Override
  public HostTelemetrySnapshot hostTelemetry() {
    return TelemetryController.currentHostSnapshot();
  }

  @Override
  public Optional<EventMeasurement> eventMeasurement() {
    return Optional.ofNullable(LayMonitor.controller(EventController.class));
  }

  @Override
  public Optional<CostShares> costShares() {
    ObserverController observer = LayMonitor.controller(ObserverController.class);
    if (observer == null) {
      return Optional.empty();
    }
    CostSnapshot snapshot = observer.costSnapshot();
    return Optional.of(new CostShares(snapshot.total(), snapshot.maxChunk(), snapshot.maxWorld()));
  }

  @Override
  public OptionalDouble readAndResetFeatureCounter(FeatureCounter counter) {
    return switch (counter) {
      case CROP_BLOCKS_ADVANCED -> {
        FeatureCropFastForward feature = LayMonitor.feature(FeatureCropFastForward.class);
        yield feature == null ? OptionalDouble.empty() : OptionalDouble.of(feature.readAndResetBlocksAdvanced());
      }
      case EXPLOSIONS -> {
        FeatureExplosionPacketBatching feature = LayMonitor.feature(FeatureExplosionPacketBatching.class);
        yield feature == null ? OptionalDouble.empty() : OptionalDouble.of(feature.readAndResetExplosions());
      }
      case EXPLOSION_CLUSTERS -> {
        FeatureExplosionPacketBatching feature = LayMonitor.feature(FeatureExplosionPacketBatching.class);
        yield feature == null ? OptionalDouble.empty() : OptionalDouble.of(feature.readAndResetClusters());
      }
      case HOPPER_CHAIN_TICKS_SAVED -> {
        FeatureHopperChainCoalescing feature = LayMonitor.feature(FeatureHopperChainCoalescing.class);
        yield feature == null ? OptionalDouble.empty() : OptionalDouble.of(feature.readAndResetTicksSaved());
      }
      case LAZY_GRAVITY_PROJECTED_SKIPPED_TICKS -> {
        FeatureLazyGravity feature = LayMonitor.feature(FeatureLazyGravity.class);
        yield feature == null ? OptionalDouble.empty() : OptionalDouble.of(feature.readAndResetProjectedSkippedTicks());
      }
      case SPAWNER_LIGHT_CACHE_SKIPPED -> {
        FeatureSpawnerLightCache feature = LayMonitor.feature(FeatureSpawnerLightCache.class);
        yield feature == null ? OptionalDouble.empty() : OptionalDouble.of(feature.readAndResetSkipped());
      }
      case PDC_WRITES_DEFERRED -> {
        PdcWriteBatcher batcher = LayMonitor.controller(PdcWriteBatcher.class);
        yield batcher == null ? OptionalDouble.empty() : OptionalDouble.of(batcher.readAndResetDeferred());
      }
    };
  }
}
