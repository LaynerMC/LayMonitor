package art.arcane.laymonitor.platform.bukkit.command;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.benchmark.EnvironmentReport;
import art.arcane.laymonitor.content.directorcommand.EnvironmentCommands;
import art.arcane.laymonitor.platform.bukkit.BukkitCommandSender;
import art.arcane.laymonitor.util.plugin.VolmitSender;
import art.arcane.volmlib.util.web.MclogsClient;
import org.bukkit.Bukkit;

public final class BukkitCommandEnvironment {
  private final EnvironmentReport report = new EnvironmentReport(new MclogsClient());

  public void info(VolmitSender sender) {
    EnvironmentCommands.info(sender, LayMonitor.instance.getDescription().getVersion(), Bukkit.getVersion());
    report.upload(BukkitCommandSender.bukkit(sender));
  }
}
