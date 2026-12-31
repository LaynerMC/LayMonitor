package art.arcane.laymonitor.content.feature;

import art.arcane.laymonitor.api.feature.LayMonitorFeature;
import art.arcane.laymonitor.api.rendering.MegamapGrid;
import art.arcane.laymonitor.api.rendering.LayMonitorRenderer;

@art.arcane.laymonitor.util.project.config.ConfigDescription("Configuration for the Adapt Ability Impact List Map feature.")
public class FeatureAdaptAbilityImpactListMap extends LayMonitorFeature implements LayMonitorRenderer {
  public static final String ID = AdaptAbilityImpactListRenderer.ID;

  @art.arcane.laymonitor.util.project.config.ConfigDoc(value = "Maximum rows drawn per map tile, or 0 to fill the available height.", impact = "Zero lets a taller map wall list every ability; a fixed value multiplies by the number of vertical tiles, so a taller wall still lists more abilities.")
  private int maxRowsPerTile = 0;
  private final transient AdaptAbilityImpactListRenderer renderer = new AdaptAbilityImpactListRenderer(
      MapFeatureHosts.integrations(),
      MapFeatureHosts.anchors(),
      () -> maxRowsPerTile
  );

  public FeatureAdaptAbilityImpactListMap() {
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
