package art.arcane.laymonitor.core.controller;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.monitor.configuration.MonitorConfiguration;
import art.arcane.laymonitor.client.server.ClientUiService;
import art.arcane.laymonitor.client.server.PlatformClientHost;
import art.arcane.laymonitor.model.LayMonitorPlayer;
import art.arcane.laymonitor.platform.bukkit.BukkitClientLink;
import art.arcane.laymonitor.util.plugin.IController;

import java.util.UUID;

/** The LayMonitor client mod on Bukkit: the {@code laymonitor:ui} plugin channel and the client service behind it. */
public class ClientController implements IController {
  private transient BukkitClientLink link;
  private transient ClientUiService service;

  @Override
  public String getId() {
    return "client";
  }

  @Override
  public String getName() {
    return "Client";
  }

  @Override
  public void loadConfiguration() {
  }

  @Override
  public void start() {
  }

  @Override
  public void postStart() {
    WebController web = LayMonitor.controller(WebController.class);
    if (web == null) {
      return;
    }
    service = new ClientUiService(new PlatformClientHost(web, ClientController::monitor, LayMonitor.instance.getDescription().getVersion()));
    service.start();
    link = new BukkitClientLink(LayMonitor.instance);
    link.start();
  }

  @Override
  public void stop() {
    if (service != null) {
      service.stop();
      service = null;
    }
    if (link != null) {
      link.stop();
      link = null;
    }
  }

  private static MonitorConfiguration monitor(UUID playerId) {
    PlayerController players = LayMonitor.controller(PlayerController.class);
    LayMonitorPlayer player = players == null ? null : players.getPlayers().get(playerId);
    return player == null ? null : player.getSettings().getMonitorConfiguration();
  }
}
