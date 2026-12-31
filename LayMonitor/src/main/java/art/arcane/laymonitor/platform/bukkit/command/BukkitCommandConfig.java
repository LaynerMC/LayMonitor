package art.arcane.laymonitor.platform.bukkit.command;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.core.controller.PlayerController;
import art.arcane.laymonitor.core.gui.LayMonitorConfigGUI;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.localization.catalog.CommandMessages;
import art.arcane.laymonitor.platform.bukkit.BukkitCommandSender;
import art.arcane.laymonitor.util.plugin.VolmitSender;
import org.bukkit.entity.Player;

public final class BukkitCommandConfig {
  public void gui(VolmitSender sender) {
    Player player = BukkitCommandSender.player(sender);
    if (!LayMonitorConfigGUI.canConfigure(player)) {
      LayMonitorLanguage.sendPrefixed(sender, CommandMessages.CONFIG_PERMISSION);
      return;
    }

    LayMonitorConfigGUI.open(player);
  }

  public void monitor(VolmitSender sender) {
    Player player = BukkitCommandSender.player(sender);
    if (player == null) {
      return;
    }
    LayMonitorConfigGUI.openMonitor(player, LayMonitor.controller(PlayerController.class).getPlayer(player).getSettings().getMonitorConfiguration(),
        (c) -> LayMonitor.controller(PlayerController.class).getPlayer(player).saveSettings());
  }
}
