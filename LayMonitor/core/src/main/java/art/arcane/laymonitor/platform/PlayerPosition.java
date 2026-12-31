package art.arcane.laymonitor.platform;

import java.util.UUID;

/**
 * Where a player was when LayMonitor's player index last saw them.
 */
public record PlayerPosition(UUID playerId, UUID worldId, double x, double y, double z) {
}
