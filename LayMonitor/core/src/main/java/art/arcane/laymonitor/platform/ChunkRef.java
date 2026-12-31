package art.arcane.laymonitor.platform;

import java.util.UUID;

public record ChunkRef(UUID worldId, int chunkX, int chunkZ) {
}
