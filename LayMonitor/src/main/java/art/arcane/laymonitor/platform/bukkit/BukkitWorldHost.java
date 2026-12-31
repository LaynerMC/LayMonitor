package art.arcane.laymonitor.platform.bukkit;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.core.controller.EntityController;
import art.arcane.laymonitor.core.controller.NearbyPlayerIndexController;
import art.arcane.laymonitor.core.controller.NearbyPlayerIndexController.PlayerViewSnapshot;
import art.arcane.laymonitor.platform.GameLocation;
import art.arcane.laymonitor.platform.PlayerPosition;
import art.arcane.laymonitor.platform.LayMonitorPlayer;
import art.arcane.laymonitor.platform.LayMonitorWorld;
import art.arcane.laymonitor.platform.WorldHost;
import art.arcane.laymonitor.util.common.scheduling.J;
import art.arcane.volmlib.util.bukkit.WorldIdentity;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

final class BukkitWorldHost implements WorldHost {
  @Override
  public List<LayMonitorWorld> worlds() {
    List<World> worlds = Bukkit.getWorlds();
    List<LayMonitorWorld> result = new ArrayList<>(worlds.size());
    for (World world : worlds) {
      result.add(new BukkitLayMonitorWorld(world));
    }
    return result;
  }

  @Override
  public Optional<LayMonitorWorld> world(UUID worldId) {
    World world = worldId == null ? null : Bukkit.getWorld(worldId);
    return world == null ? Optional.empty() : Optional.of(new BukkitLayMonitorWorld(world));
  }

  @Override
  public String worldKey(LayMonitorWorld world) {
    return WorldIdentity.serialize((World) world.handle());
  }

  @Override
  public List<LayMonitorPlayer> onlinePlayers() {
    List<LayMonitorPlayer> result = new ArrayList<>();
    if (J.isFoliaThreading()) {
      EntityController controller = LayMonitor.controller(EntityController.class);
      Player[] players = controller == null ? null : controller.getFoliaPlayers();
      if (players != null) {
        for (Player player : players) {
          result.add(new BukkitLayMonitorPlayer(player));
        }
      }
      return result;
    }
    for (Player player : Bukkit.getOnlinePlayers()) {
      result.add(new BukkitLayMonitorPlayer(player));
    }
    return result;
  }

  @Override
  public int onlinePlayerCount() {
    return Bukkit.getOnlinePlayers().size();
  }

  @Override
  public boolean isOnline(LayMonitorPlayer player) {
    return player != null && player.handle() instanceof Player bukkit && bukkit.isOnline();
  }

  @Override
  public Optional<GameLocation> location(LayMonitorPlayer player) {
    if (player == null || !(player.handle() instanceof Player bukkit)) {
      return Optional.empty();
    }
    return Optional.ofNullable(BukkitGameEntity.location(bukkit.getLocation()));
  }

  @Override
  public boolean anyPlayerNear(GameLocation location, double radius) {
    World world = location == null ? null : Bukkit.getWorld(location.worldId());
    return world != null && LayMonitor.hasNearbyPlayer(new Location(world, location.x(), location.y(), location.z()), radius);
  }

  @Override
  public boolean isPlayerIndexReady() {
    NearbyPlayerIndexController index = LayMonitor.controller(NearbyPlayerIndexController.class);
    return index != null && index.isInitialSeedReady();
  }

  @Override
  public Optional<List<PlayerPosition>> indexedPlayers() {
    NearbyPlayerIndexController index = LayMonitor.controller(NearbyPlayerIndexController.class);
    if (index == null || !index.isInitialSeedReady()) {
      return Optional.empty();
    }
    Collection<PlayerViewSnapshot> snapshots = index.playerSnapshots();
    List<PlayerPosition> positions = new ArrayList<>(snapshots.size());
    for (PlayerViewSnapshot snapshot : snapshots) {
      positions.add(position(snapshot));
    }
    return Optional.of(positions);
  }

  @Override
  public Optional<PlayerPosition> indexedPlayer(UUID playerId) {
    NearbyPlayerIndexController index = LayMonitor.controller(NearbyPlayerIndexController.class);
    return index == null ? Optional.empty() : index.playerSnapshot(playerId).map(BukkitWorldHost::position);
  }

  private static PlayerPosition position(PlayerViewSnapshot snapshot) {
    return new PlayerPosition(snapshot.playerId(), snapshot.worldId(), snapshot.x(), snapshot.y(), snapshot.z());
  }
}
