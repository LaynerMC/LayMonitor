package art.arcane.laymonitor.content.feature;

import art.arcane.laymonitor.api.feature.CapabilityGatedFeature;
import art.arcane.laymonitor.platform.ChunkHeatmapHost;
import art.arcane.laymonitor.platform.MapAnchorHost;

import java.util.Set;

@art.arcane.laymonitor.util.project.config.ConfigDescription("Configuration for Iris Generation Pressure Overlay feature. This feature continuously monitors server behavior and applies guardrails during runtime.")
public class FeatureIrisGenerationPressureOverlay extends FeatureChunkHeatmapBase implements CapabilityGatedFeature {
  public static final String ID = IrisPressureHeatmap.ID;

  public FeatureIrisGenerationPressureOverlay() {
    super(ID);
  }

  @Override
  protected ChunkHeatmapRenderer createRenderer(ChunkHeatmapHost data, MapAnchorHost anchors) {
    return new IrisPressureHeatmap(data, anchors, this, MapFeatureHosts.integrations());
  }

  @Override
  public Set<String> requiredCapabilities() {
    return Set.of("iris");
  }
}
