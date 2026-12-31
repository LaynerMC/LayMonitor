package art.arcane.laymonitor.telemetry.heatmap;

import java.util.UUID;

public record HeatmapWorldRef(
    UUID worldId,
    String worldKey,
    String worldName,
    int spawnChunkX,
    int spawnChunkZ,
    double borderCenterBlockX,
    double borderCenterBlockZ,
    double borderSizeBlocks
) {
}
