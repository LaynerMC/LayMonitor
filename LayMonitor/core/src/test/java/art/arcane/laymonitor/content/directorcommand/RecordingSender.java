package art.arcane.laymonitor.content.directorcommand;

import art.arcane.laymonitor.platform.LayMonitorCommandSender;
import art.arcane.laymonitor.platform.LayMonitorPlayer;
import art.arcane.volmlib.util.plugin.ComponentText;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class RecordingSender implements LayMonitorCommandSender {
  final List<String> lines = new ArrayList<>();

  @Override
  public String name() {
    return "console";
  }

  @Override
  public boolean isPlayer() {
    return false;
  }

  @Override
  public Optional<LayMonitorPlayer> player() {
    return Optional.empty();
  }

  @Override
  public boolean hasPermission(String node) {
    return true;
  }

  @Override
  public boolean isOp() {
    return true;
  }

  @Override
  public void send(ComponentText message) {
    lines.add(message.plain());
  }

  @Override
  public void sendMessage(String message) {
    lines.add(message);
  }

  @Override
  public Object handle() {
    return this;
  }
}
