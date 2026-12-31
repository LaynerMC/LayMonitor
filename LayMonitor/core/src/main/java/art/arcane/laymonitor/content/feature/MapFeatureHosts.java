package art.arcane.laymonitor.content.feature;

import art.arcane.laymonitor.platform.ChunkHeatmapHost;
import art.arcane.laymonitor.platform.EventMeasurement;
import art.arcane.laymonitor.platform.IntegrationMetricsHost;
import art.arcane.laymonitor.platform.MapAnchorHost;
import art.arcane.laymonitor.platform.MapDataHost;
import art.arcane.laymonitor.platform.MapRenderTarget;
import art.arcane.laymonitor.platform.LayMonitorPlatform;
import art.arcane.laymonitor.platform.LayMonitorPlatforms;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The platform hosts the feature maps draw from, looked up when a renderer is first needed.
 */
final class MapFeatureHosts {
  private MapFeatureHosts() {
  }

  static ChunkHeatmapHost heatmaps() {
    return platform().flatMap(LayMonitorPlatform::chunkHeatmapHost)
        .orElseThrow(() -> new IllegalStateException("No chunk heatmap host on this platform"));
  }

  static MapAnchorHost anchors() {
    return platform().flatMap(LayMonitorPlatform::mapAnchorHost).orElse(MapAnchorHost.NONE);
  }

  static IntegrationMetricsHost integrations() {
    return platform().flatMap(LayMonitorPlatform::integrationMetricsHost).orElse(IntegrationMetricsHost.NONE);
  }

  static Optional<MapDataHost> data() {
    return platform().flatMap(LayMonitorPlatform::mapDataHost);
  }

  static boolean viewerOnline(UUID viewerId) {
    return viewerId != null && data().map((MapDataHost host) -> host.isViewerOnline(viewerId)).orElse(false);
  }

  static AnimusMetrics.Snapshot animus() {
    return data().map(MapDataHost::animusSnapshot).orElse(AnimusMetrics.Snapshot.empty());
  }

  static EventMeasurement events() {
    return data().map(MapDataHost::eventMeasurement).orElse(null);
  }

  static Map<String, Long> irisBiomes(MapRenderTarget target) {
    return data().map((MapDataHost host) -> host.irisBiomeBuckets(target)).orElse(SharePieRenderer.newCounterMap());
  }

  private static Optional<LayMonitorPlatform> platform() {
    return Optional.ofNullable(LayMonitorPlatforms.getOrNull());
  }
}
