package art.arcane.laymonitor.content.directorcommand;

import art.arcane.laymonitor.core.bridge.BridgeHealthReport;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.localization.catalog.CommandMessages;
import art.arcane.volmlib.util.localization.MessageArgument;

/**
 * The report of {@code /laymonitor bridge status}. Platforms without NMS bridges pass an empty report.
 */
public final class BridgeCommands {
  private BridgeCommands() {
  }

  public static void status(Object sender, BridgeHealthReport report) {
    if (report.entries().isEmpty()) {
      LayMonitorLanguage.sendPrefixed(sender, CommandMessages.BRIDGE_NONE);
      return;
    }
    LayMonitorLanguage.sendPrefixed(sender, CommandMessages.BRIDGE_SUMMARY,
        MessageArgument.untrusted("available", report.availableCount()),
        MessageArgument.untrusted("unavailable", report.unavailableCount()));
    for (BridgeHealthReport.BridgeHealthEntry entry : report.entries()) {
      LayMonitorLanguage.send(sender,
          entry.available() ? CommandMessages.BRIDGE_ENTRY_AVAILABLE : CommandMessages.BRIDGE_ENTRY_UNAVAILABLE,
          MessageArgument.untrusted("id", entry.logicalId()),
          MessageArgument.untrusted("detail", entry.available() ? entry.resolutionSummary() : entry.failureReason()));
    }
  }
}
