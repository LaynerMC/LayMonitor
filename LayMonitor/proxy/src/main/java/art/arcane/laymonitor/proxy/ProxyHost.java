package art.arcane.laymonitor.proxy;

import art.arcane.laymonitor.telemetry.network.NetworkView;
import art.arcane.laymonitor.platform.LayMonitorCommandSender;

import java.io.File;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

/** What LayMonitor needs from Velocity or BungeeCord beyond the server list: its folder, log, players and console. */
public interface ProxyHost extends NetworkView {
  File dataFolder();

  Logger logger();

  /** The logger whose lines LayMonitor Web's console shows next to the Log4j capture. */
  Logger consoleLogger();

  /** {@code host:port} players connect to. */
  String bindAddress();

  String motd();

  Map<UUID, Integer> playerPings();

  boolean dispatchConsoleCommand(String command);

  /** A Velocity or BungeeCord command source as LayMonitor's command sender. */
  Optional<LayMonitorCommandSender> sender(Object handle);
}
