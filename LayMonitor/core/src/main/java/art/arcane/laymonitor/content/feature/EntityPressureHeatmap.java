package art.arcane.laymonitor.content.feature;

import art.arcane.laymonitor.telemetry.heatmap.HeatmapWorldRef;
import art.arcane.laymonitor.content.sampler.SamplerEntities;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.localization.catalog.RendererMessages;
import art.arcane.laymonitor.platform.ChunkHeatmapHost;
import art.arcane.laymonitor.platform.MapAnchorHost;
import art.arcane.laymonitor.util.data.TinyColor;

public class EntityPressureHeatmap extends ChunkHeatmapRenderer {
  public static final String ID = "entity-pressure-heatmap";

  public EntityPressureHeatmap(ChunkHeatmapHost data, MapAnchorHost anchors, Settings settings) {
    super(ID, data, anchors, settings);
  }

  @Override
  protected String mapLabel() {
    return LayMonitorLanguage.raw(RendererMessages.TITLE_ENTITY_PRESSURE);
  }

  @Override
  protected TinyColor headerColor() {
    return new TinyColor(150, 104, 46);
  }

  @Override
  protected TinyColor backgroundColor() {
    return new TinyColor(5, 7, 14);
  }
  @Override
  protected double chunkScore(HeatmapWorldRef world, int chunkX, int chunkZ) {
    return chunkSample(world, chunkX, chunkZ, SamplerEntities.ID);
  }

  @Override
  protected TinyColor colorFor(double normalized, double rawScore) {
    if (normalized < 0.5D) {
      return gradient(normalized * 2D, new TinyColor(32, 110, 255), new TinyColor(80, 255, 120));
    }
    return gradient((normalized - 0.5D) * 2D, new TinyColor(80, 255, 120), new TinyColor(255, 80, 30));
  }
}
