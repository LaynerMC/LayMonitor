package art.arcane.laymonitor.content.feature;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.core.controller.IntegrationController;
import art.arcane.laymonitor.core.integration.RemoteSamplerBridge;
import art.arcane.laymonitor.platform.bukkit.BukkitPlayerHost;
import art.arcane.laymonitor.testutil.Fakes;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

class FeatureIrisTerrainSurgeGuardMoveTest {
  @Test
  void movesInsideOneChunkNeverEvaluateTheSurgeVerdict() {
    FeatureIrisTerrainSurgeGuard guard = new FeatureIrisTerrainSurgeGuard();
    World world = Fakes.world("surge");

    BukkitPlayerHost host = new BukkitPlayerHost();
    host.onMove(guard::move);

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      host.on(move(world, 1D, 1D, 14D, 14D));
      host.on(move(world, 2D, 2D, 3D, 9D));

      laymonitor.verify(() -> LayMonitor.controller(IntegrationController.class), Mockito.never());
    }
  }

  @Test
  void crossChunkMovesReuseTheWorldVerdictWithinOneSecond() {
    FeatureIrisTerrainSurgeGuard guard = new FeatureIrisTerrainSurgeGuard();
    World world = Fakes.world("surge");
    IntegrationController integration = Mockito.mock(IntegrationController.class);
    RemoteSamplerBridge bridge = Mockito.mock(RemoteSamplerBridge.class);
    Mockito.when(integration.getRemoteSamplerBridge()).thenReturn(bridge);

    BukkitPlayerHost host = new BukkitPlayerHost();
    host.onMove(guard::move);

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class);
         MockedStatic<Bukkit> bukkit = Mockito.mockStatic(Bukkit.class)) {
      laymonitor.when(() -> LayMonitor.controller(IntegrationController.class)).thenReturn(integration);
      bukkit.when(() -> Bukkit.getWorld(world.getUID())).thenReturn(world);

      host.on(move(world, 1D, 1D, 17D, 1D));
      host.on(move(world, 17D, 1D, 33D, 1D));
      host.on(move(world, 33D, 1D, 49D, 1D));

      laymonitor.verify(() -> LayMonitor.controller(IntegrationController.class), Mockito.times(1));
    }
  }

  private static PlayerMoveEvent move(World world, double fromX, double fromZ, double toX, double toZ) {
    PlayerMoveEvent event = Mockito.mock(PlayerMoveEvent.class);
    Player player = Fakes.player("walker", world);
    Mockito.when(event.getPlayer()).thenReturn(player);
    Mockito.when(event.getFrom()).thenReturn(new Location(world, fromX, 64D, fromZ));
    Mockito.when(event.getTo()).thenReturn(new Location(world, toX, 64D, toZ));
    return event;
  }
}
