package art.arcane.laymonitor.content.feature;

import art.arcane.laymonitor.api.feature.CapabilityGatedFeature;
import art.arcane.laymonitor.platform.ChunkHeatmapHost;
import art.arcane.laymonitor.platform.MapAnchorHost;

import java.util.Set;

@art.arcane.laymonitor.util.project.config.ConfigDescription("Configuration for Adapt Runtime Pressure Overlay feature. This feature continuously monitors server behavior and applies guardrails during runtime.")
public class FeatureAdaptRuntimePressureOverlay extends FeatureChunkHeatmapBase implements CapabilityGatedFeature {
  public static final String ID = AdaptPressureHeatmap.ID;

  public FeatureAdaptRuntimePressureOverlay() {
    super(ID);
  }

  @Override
  protected ChunkHeatmapRenderer createRenderer(ChunkHeatmapHost data, MapAnchorHost anchors) {
    return new AdaptPressureHeatmap(data, anchors, this, MapFeatureHosts.integrations());
  }

  @Override
  public Set<String> requiredCapabilities() {
    return Set.of("adapt");
  }
}
