package art.arcane.laymonitor.platform.bukkit;

import art.arcane.laymonitor.platform.LayMonitorPlayer;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public record BukkitLayMonitorPlayer(Player player) implements LayMonitorPlayer {
  public BukkitLayMonitorPlayer {
    Objects.requireNonNull(player, "player");
  }

  @Override
  public UUID id() {
    return player.getUniqueId();
  }

  @Override
  public String name() {
    return player.getName();
  }

  @Override
  public Locale locale() {
    String tag = player.getLocale();
    return tag == null || tag.isBlank() ? Locale.ROOT : Locale.forLanguageTag(tag.replace('_', '-'));
  }

  @Override
  public boolean hasPermission(String node) {
    return player.hasPermission(node);
  }

  @Override
  public void sendMessage(String message) {
    player.sendMessage(message);
  }

  @Override
  public Object handle() {
    return player;
  }
}
