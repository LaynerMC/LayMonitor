package art.arcane.laymonitor.content.directorcommand;

import art.arcane.laymonitor.client.server.ClientUiService;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.localization.catalog.CommandMessages;
import art.arcane.laymonitor.util.director.DirectorExecutor;
import art.arcane.laymonitor.util.plugin.VolmitSender;
import art.arcane.volmlib.util.director.DirectorOrigin;
import art.arcane.volmlib.util.director.annotations.Director;
import art.arcane.volmlib.util.format.Form;
import art.arcane.volmlib.util.localization.MessageArgument;

import java.util.Locale;

/** {@code /laymonitor client status}: who is connected with the LayMonitor client mod and what it costs. */
@Director(
    name = "client",
    origin = DirectorOrigin.BOTH,
    description = "Players connected with the LayMonitor client mod",
    descriptionKey = "command.description.client"
)
public class CommandClient implements DirectorExecutor {
  @Director(
      name = "status",
      description = "Show the LayMonitor client sessions and their traffic",
      descriptionKey = "command.description.client.status"
  )
  public void status() {
    VolmitSender sender = sender();
    ClientUiService service = ClientUiService.current();
    if (service == null) {
      LayMonitorLanguage.sendPrefixed(sender, CommandMessages.CLIENT_NOT_RUNNING);
      return;
    }
    ClientUiService.Status status = service.status();
    LayMonitorLanguage.sendPrefixed(sender, CommandMessages.CLIENT_STATUS,
        MessageArgument.untrusted("state", LayMonitorLanguage.plain(status.enabled() ? CommandMessages.CLIENT_ON : CommandMessages.CLIENT_OFF)),
        MessageArgument.untrusted("count", status.sessions().size()),
        MessageArgument.untrusted("rate", Form.memSize(status.bytesPerSecond(), 1)),
        MessageArgument.untrusted("requests", status.requests()));
    for (ClientUiService.SessionStatus session : status.sessions()) {
      LayMonitorLanguage.sendPrefixed(sender, CommandMessages.CLIENT_SESSION,
          MessageArgument.untrusted("name", session.name()),
          MessageArgument.untrusted("role", session.role().name().toLowerCase(Locale.ROOT)),
          MessageArgument.untrusted("samplers", session.samplers()),
          MessageArgument.untrusted("period", session.periodMs()),
          MessageArgument.untrusted("rate", Form.memSize(session.hudBytesPerSecond(), 1)),
          MessageArgument.untrusted("requests", session.requests()),
          MessageArgument.untrusted("actionbar", LayMonitorLanguage.plain(session.replaceVanilla() ? CommandMessages.CLIENT_OFF : CommandMessages.CLIENT_ON)));
    }
  }
}
