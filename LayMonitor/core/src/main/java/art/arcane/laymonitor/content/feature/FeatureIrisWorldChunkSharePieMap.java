package art.arcane.laymonitor.content.feature;

import art.arcane.laymonitor.api.feature.LayMonitorFeature;
import art.arcane.laymonitor.api.rendering.MegamapGrid;
import art.arcane.laymonitor.api.rendering.LayMonitorRenderer;


@art.arcane.laymonitor.util.project.config.ConfigDescription("Configuration for Iris World Chunk Share Pie Map feature. This feature continuously monitors server behavior and applies guardrails during runtime.")
public class FeatureIrisWorldChunkSharePieMap extends LayMonitorFeature implements LayMonitorRenderer {
  public static final String ID = IrisWorldSharePieRenderer.ID;
  private final transient IrisWorldSharePieRenderer renderer = new IrisWorldSharePieRenderer(
      MapFeatureHosts.integrations(),
      MapFeatureHosts::viewerOnline
  );

  public FeatureIrisWorldChunkSharePieMap() {
    super(ID);
  }

  @Override
  public MegamapGrid.MegamapCapability megamapCapability() {
    return renderer.megamapCapability();
  }

  @Override
  public void render() {
    renderer.render();
  }
}
