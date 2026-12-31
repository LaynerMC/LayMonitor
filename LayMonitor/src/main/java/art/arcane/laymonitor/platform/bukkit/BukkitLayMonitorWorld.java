package art.arcane.laymonitor.platform.bukkit;

import art.arcane.laymonitor.platform.LayMonitorWorld;
import org.bukkit.World;

import java.util.Objects;
import java.util.UUID;

public record BukkitLayMonitorWorld(World world) implements LayMonitorWorld {
  public BukkitLayMonitorWorld {
    Objects.requireNonNull(world, "world");
  }

  @Override
  public UUID id() {
    return world.getUID();
  }

  @Override
  public String name() {
    return world.getName();
  }

  @Override
  public Object handle() {
    return world;
  }
}
