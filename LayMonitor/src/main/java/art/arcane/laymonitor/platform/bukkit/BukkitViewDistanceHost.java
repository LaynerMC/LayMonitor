package art.arcane.laymonitor.platform.bukkit;

import art.arcane.laymonitor.platform.LayMonitorWorld;
import art.arcane.laymonitor.platform.ViewDistanceHost;
import art.arcane.laymonitor.util.project.world.DistanceSupport;
import org.bukkit.Bukkit;
import org.bukkit.World;

final class BukkitViewDistanceHost implements ViewDistanceHost {
  @Override
  public boolean supportsWorldDistance() {
    return DistanceSupport.supportsWorldDistanceSetters();
  }

  @Override
  public int serverViewDistance() {
    return Bukkit.getServer().getViewDistance();
  }

  @Override
  public int serverSimulationDistance() {
    return Bukkit.getServer().getSimulationDistance();
  }

  @Override
  public int viewDistance(LayMonitorWorld world) {
    return ((World) world.handle()).getViewDistance();
  }

  @Override
  public int simulationDistance(LayMonitorWorld world) {
    return ((World) world.handle()).getSimulationDistance();
  }

  @Override
  public void setViewDistance(LayMonitorWorld world, int distance) {
    DistanceSupport.set((World) world.handle(), DistanceSupport.DistanceType.VIEW, distance);
  }

  @Override
  public void setSimulationDistance(LayMonitorWorld world, int distance) {
    DistanceSupport.set((World) world.handle(), DistanceSupport.DistanceType.SIMULATION, distance);
  }
}
