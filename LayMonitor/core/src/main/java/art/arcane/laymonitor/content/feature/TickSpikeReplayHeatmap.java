package art.arcane.laymonitor.content.feature;

import art.arcane.laymonitor.api.rendering.MapTheme;
import art.arcane.laymonitor.api.rendering.MegamapGrid;
import art.arcane.laymonitor.api.rendering.Region;
import art.arcane.laymonitor.api.rendering.RendererLayout;
import art.arcane.laymonitor.telemetry.heatmap.HeatmapWorldRef;
import art.arcane.laymonitor.core.controller.LoadedChunkCoordinate;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.localization.catalog.RendererMessages;
import art.arcane.laymonitor.platform.ChunkHeatmapHost;
import art.arcane.laymonitor.platform.MapAnchorHost;
import art.arcane.laymonitor.platform.timing.SaveTimings;
import art.arcane.laymonitor.util.data.TinyColor;
import art.arcane.volmlib.util.localization.MessageArgument;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Where recent tick spikes came from, drawn from a {@link TickSpikeReplay}.
 */
public class TickSpikeReplayHeatmap extends ChunkHeatmapRenderer {
  public static final String ID = "tick-spike-origin-replay-map";
  private final TickSpikeReplay replay;

  public TickSpikeReplayHeatmap(ChunkHeatmapHost data, MapAnchorHost anchors, Settings settings, TickSpikeReplay replay) {
    super(ID, data, anchors, settings);
    this.replay = replay;
  }

  @Override
  protected String mapLabel() {
    return LayMonitorLanguage.raw(RendererMessages.TITLE_TICK_SPIKE_REPLAY);
  }

  @Override
  protected TinyColor headerColor() {
    return new TinyColor(168, 86, 34);
  }

  @Override
  protected TinyColor backgroundColor() {
    return new TinyColor(18, 9, 5);
  }

  @Override
  protected double chunkScore(HeatmapWorldRef world, int chunkX, int chunkZ) {
    return replay.heat(world.worldId(), chunkX, chunkZ);
  }

  @Override
  protected TinyColor colorFor(double normalized, double rawScore) {
    if (normalized < 0.5D) {
      return gradient(normalized * 2D, new TinyColor(70, 40, 0), new TinyColor(255, 120, 10));
    }

    return gradient((normalized - 0.5D) * 2D, new TinyColor(255, 120, 10), new TinyColor(255, 240, 180));
  }

  @Override
  protected void renderOverlay(Map<LoadedChunkCoordinate, Double> score, double min, double max) {
    replay.recentSaveStall(System.currentTimeMillis()).ifPresent(this::drawSaveStall);
    MegamapGrid.MegamapDetail detail = megamapDetail();
    if (score.isEmpty() || !detail.atLeast(MegamapGrid.MegamapDetail.EXPANDED)) {
      return;
    }

    int limit = detail.atLeast(MegamapGrid.MegamapDetail.RICH) ? 8 : 3;
    List<Map.Entry<LoadedChunkCoordinate, Double>> ranked = highest(score, limit);

    int scale = uiScale();
    int marker = Math.max(2, 3 * scale);
    for (int i = 0; i < ranked.size(); i++) {
      Map.Entry<LoadedChunkCoordinate, Double> entry = ranked.get(i);
      Pixel pixel = projectChunk(entry.getKey());
      Region badge = new Region(pixel.x() - marker, pixel.y() - marker, (2 * marker) + 1, (2 * marker) + 1);
      border(badge, MapTheme.TEXT_STRONG, Math.max(1, scale));

      Region label = new Region(badge.right() + scale, pixel.y() - (MapTheme.lineHeight(scale) / 2), 40 * scale, MapTheme.lineHeight(scale));
      textIn(label, 0, 0, "#" + (i + 1) + " " + RendererLayout.compact(entry.getValue()), MapTheme.TEXT_STRONG);
    }
  }

  private void drawSaveStall(SaveTimings.Save save) {
    String text = LayMonitorLanguage.raw(
        save.kind() == SaveTimings.Kind.AUTOSAVE ? RendererMessages.TICK_SPIKE_AUTOSAVE : RendererMessages.TICK_SPIKE_SAVE,
        MessageArgument.untrusted("duration", RendererLayout.compact(save.durationMs()) + " ms")
    );
    int scale = uiScale();
    Region line = bodyRegion().bottomBand(MapTheme.lineHeight(scale));
    fill(line, MapTheme.SURFACE_2);
    textIn(line, scale, 0, text, MapTheme.WARN);
    String world = save.slowestWorld();
    if (!world.isBlank() && textWidth(text) + textWidth(world) + (3 * MapTheme.gutter(scale)) <= line.width()) {
      textRightIn(line, scale, 0, world, MapTheme.TEXT_MUTED);
    }
  }

  private static List<Map.Entry<LoadedChunkCoordinate, Double>> highest(Map<LoadedChunkCoordinate, Double> score, int limit) {
    List<Map.Entry<LoadedChunkCoordinate, Double>> ranked = new ArrayList<>(limit);
    for (Map.Entry<LoadedChunkCoordinate, Double> candidate : score.entrySet()) {
      double value = candidate.getValue() == null ? 0D : candidate.getValue();
      if (ranked.size() >= limit && value <= ranked.get(ranked.size() - 1).getValue()) {
        continue;
      }

      int slot = 0;
      while (slot < ranked.size() && ranked.get(slot).getValue() >= value) {
        slot++;
      }

      ranked.add(slot, candidate);
      if (ranked.size() > limit) {
        ranked.remove(ranked.size() - 1);
      }
    }

    return ranked;
  }
}
