package art.arcane.laymonitor.platform;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Loaded worlds and the players in them.
 */
public interface WorldHost {
  List<LayMonitorWorld> worlds();

  Optional<LayMonitorWorld> world(UUID worldId);

  /**
   * The world's namespaced key, such as {@code minecraft:overworld}, as per-world config keys spell it.
   */
  String worldKey(LayMonitorWorld world);

  List<LayMonitorPlayer> onlinePlayers();

  int onlinePlayerCount();

  boolean isOnline(LayMonitorPlayer player);

  Optional<GameLocation> location(LayMonitorPlayer player);

  /**
   * True when any player stands within {@code radius} blocks of the location.
   */
  boolean anyPlayerNear(GameLocation location, double radius);

  /**
   * True once LayMonitor's player index has seen every online player once.
   */
  boolean isPlayerIndexReady();

  /**
   * Player positions from LayMonitor's player index; empty until {@link #isPlayerIndexReady()}.
   */
  Optional<List<PlayerPosition>> indexedPlayers();

  /**
   * One player's last indexed position; empty when the index does not know the player yet.
   */
  Optional<PlayerPosition> indexedPlayer(UUID playerId);
}
