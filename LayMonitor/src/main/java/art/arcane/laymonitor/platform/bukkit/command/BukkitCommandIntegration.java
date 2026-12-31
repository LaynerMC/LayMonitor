package art.arcane.laymonitor.platform.bukkit.command;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.content.directorcommand.IntegrationCommands;
import art.arcane.laymonitor.core.controller.IntegrationController;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.localization.catalog.CommandMessages;
import art.arcane.laymonitor.model.LayMonitorConfiguration;
import art.arcane.laymonitor.util.plugin.VolmitSender;

import java.util.ArrayList;
import java.util.List;

public final class BukkitCommandIntegration {
  public void status(VolmitSender sender) {
    IntegrationController controller = LayMonitor.controller(IntegrationController.class);
    if (controller == null) {
      LayMonitorLanguage.sendPrefixed(sender, CommandMessages.INTEGRATION_NOT_READY);
      return;
    }

    List<IntegrationCommands.Entry> entries = new ArrayList<>();
    for (IntegrationController.IntegrationStatus status : controller.statuses()) {
      entries.add(new IntegrationCommands.Entry(status.pluginId(), status.health().name().toLowerCase(),
          status.protocol(), status.lastHeartbeatMs(), status.message()));
    }
    String correlation = LayMonitorConfiguration.get().isVerbose() ? controller.getLastCorrelationMessage() : null;
    IntegrationCommands.status(sender, entries, correlation, controller.recentTimeline(4), System.currentTimeMillis());
  }
}
