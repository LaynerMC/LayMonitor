package art.arcane.laymonitor.platform.bukkit.command;

import art.arcane.laymonitor.client.server.screens.NativeScreens;
import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.rendering.LayMonitorRenderer;
import art.arcane.laymonitor.core.controller.FeatureController;
import art.arcane.laymonitor.core.controller.MapController;
import art.arcane.laymonitor.core.controller.PlayerController;
import art.arcane.laymonitor.core.controller.TweakController;
import art.arcane.laymonitor.core.gui.LayMonitorMapGUI;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.model.LayMonitorPlayer;
import art.arcane.laymonitor.localization.catalog.CommandMessages;
import art.arcane.laymonitor.localization.catalog.RuntimeMessages;
import art.arcane.laymonitor.util.common.scheduling.J;
import art.arcane.laymonitor.platform.bukkit.BukkitCommandSender;
import art.arcane.laymonitor.util.plugin.VolmitSender;
import art.arcane.volmlib.util.localization.MessageArgument;
import art.arcane.volmlib.util.scheduling.FoliaScheduler;
import org.bukkit.command.CommandSender;

import java.util.UUID;

public final class BukkitCommandLayMonitor {

  public void monitor(VolmitSender sender) {
    LayMonitorPlayer player = LayMonitor.controller(PlayerController.class).getPlayer(BukkitCommandSender.player(sender));
    UUID playerId = BukkitCommandSender.player(sender).getUniqueId();
    boolean enabled = NativeScreens.shared().monitorToggle(playerId, player.isActionBarMonitoring());
    player.setActionBarMonitoring(enabled);
    NativeScreens.shared().monitor(playerId, enabled);
    LayMonitorLanguage.sendPrefixed(sender, enabled ? RuntimeMessages.MONITOR_ENABLED : RuntimeMessages.MONITOR_DISABLED);
  }
  public void map(VolmitSender sender, String rendererId) {
    MapController maps = LayMonitor.controller(MapController.class);
    LayMonitorRenderer renderer = rendererId == null || maps == null || maps.getRenderers() == null ? null
        : maps.getRenderers().values().stream().filter(r -> r.getId().equalsIgnoreCase(rendererId)).findFirst().orElse(null);
    if (renderer == null || "unknown".equalsIgnoreCase(renderer.getId())) {
      LayMonitorMapGUI.open(BukkitCommandSender.player(sender));
      return;
    }

    LayMonitor.controller(MapController.class).openRenderer(BukkitCommandSender.player(sender), renderer);
  }

  public void monitoringOnly(VolmitSender sender) {
    CommandSender commandSender = BukkitCommandSender.bukkit(sender);
    Runnable toggle = () -> toggleMonitoringOnly(commandSender);

    if (J.isFoliaThreading()) {
      if (!FoliaScheduler.runGlobal(LayMonitor.instance, toggle)) {
        LayMonitorLanguage.sendPrefixed(commandSender, CommandMessages.MONITORING_ONLY_SCHEDULE_FAILED);
      }
      return;
    }

    toggle.run();
  }

  private void toggleMonitoringOnly(CommandSender commandSender) {
    FeatureController featureController = LayMonitor.controller(FeatureController.class);
    TweakController tweakController = LayMonitor.controller(TweakController.class);
    if (featureController == null || featureController.getFeatures() == null
        || tweakController == null || tweakController.getTweaks() == null) {
      LayMonitorLanguage.sendPrefixed(commandSender, CommandMessages.MONITORING_ONLY_UNAVAILABLE);
      return;
    }

    boolean monitoringOnly = !LayMonitor.instance.isMonitoringOnly();
    LayMonitor.instance.setMonitoringOnly(monitoringOnly);
    LayMonitorLanguage.sendPrefixed(
        commandSender,
        monitoringOnly ? CommandMessages.MONITORING_ONLY_ENABLED : CommandMessages.MONITORING_ONLY_DISABLED
    );
  }
}
