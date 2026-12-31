package art.arcane.laymonitor.platform.bukkit;

import art.arcane.laymonitor.content.sampler.TickTimeSource;
import art.arcane.laymonitor.content.sampler.TickTimeSources;
import art.arcane.laymonitor.platform.TickStatsHost;
import org.bukkit.Bukkit;

import java.util.Optional;

final class BukkitTickStatsHost implements TickStatsHost {
  @Override
  public Optional<TickTimeSource> tickTimeSource() {
    return Optional.ofNullable(TickTimeSources.detect());
  }

  @Override
  public int pendingSchedulerTasks() {
    return Bukkit.getScheduler().getPendingTasks().size();
  }
}
