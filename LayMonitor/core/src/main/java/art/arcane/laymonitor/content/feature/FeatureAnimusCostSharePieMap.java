package art.arcane.laymonitor.content.feature;

import art.arcane.laymonitor.api.feature.CapabilityGatedFeature;
import art.arcane.laymonitor.api.feature.LayMonitorFeature;
import art.arcane.laymonitor.api.rendering.MegamapGrid;
import art.arcane.laymonitor.api.rendering.LayMonitorRenderer;

import java.util.Set;

@art.arcane.laymonitor.util.project.config.ConfigDescription("Configuration for the Animus Cost Share Pie Map feature.")
public class FeatureAnimusCostSharePieMap extends LayMonitorFeature implements LayMonitorRenderer, CapabilityGatedFeature {
  public static final String ID = AnimusCostSharePieRenderer.ID;
  private final transient AnimusCostSharePieRenderer renderer = new AnimusCostSharePieRenderer(
      MapFeatureHosts::animus,
      MapFeatureHosts::viewerOnline
  );

  public FeatureAnimusCostSharePieMap() {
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

  @Override
  public Set<String> requiredCapabilities() {
    return Set.of(AnimusMetrics.SOURCE_ID);
  }
}
