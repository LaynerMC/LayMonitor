package art.arcane.laymonitor.client.server;

import art.arcane.laymonitor.api.monitor.MonitoringSettings;
import art.arcane.laymonitor.api.monitor.configuration.MonitorConfiguration;
import art.arcane.laymonitor.api.web.LayMonitorWebServer;
import art.arcane.laymonitor.api.web.WebConfiguration;
import art.arcane.laymonitor.api.web.dto.IncidentSummaryDto;
import art.arcane.laymonitor.api.web.profiler.ProfileDtos;
import art.arcane.laymonitor.client.link.ApiTunnel;
import art.arcane.laymonitor.platform.PlayerHost;
import art.arcane.laymonitor.platform.LayMonitorPlatform;
import art.arcane.laymonitor.platform.LayMonitorPlatforms;
import art.arcane.laymonitor.platform.LayMonitorPlayer;
import art.arcane.laymonitor.platform.Subscription;
import art.arcane.laymonitor.platform.WebMetricsSource;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/** The client host of a running LayMonitor: its web server, the bound platform and the platform's monitor lookup. */
public final class PlatformClientHost implements ClientServerHost {
  private final LayMonitorWebServer web;
  private final Function<UUID, MonitorConfiguration> monitors;
  private final String laymonitorVersion;

  public PlatformClientHost(LayMonitorWebServer web, Function<UUID, MonitorConfiguration> monitors, String laymonitorVersion) {
    this.web = Objects.requireNonNull(web, "web");
    this.monitors = Objects.requireNonNull(monitors, "monitors");
    this.laymonitorVersion = laymonitorVersion == null ? "" : laymonitorVersion;
  }

  @Override
  public WebConfiguration.Client config() {
    return web.getConfig().getClient();
  }

  @Override
  public String serverName() {
    return web.serverName();
  }

  @Override
  public String platform() {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    return platform == null ? "" : platform.platformName();
  }

  @Override
  public String ownerNoun() {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    return platform == null ? "Plugin" : platform.ownerNounTitle();
  }

  @Override
  public String laymonitorVersion() {
    return laymonitorVersion;
  }

  @Override
  public WebMetricsSource metrics() {
    return web.metricsSource();
  }

  @Override
  public ApiTunnel tunnel() {
    return web.clientTunnel();
  }

  @Override
  public Optional<LayMonitorPlayer> player(UUID playerId) {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    return platform == null ? Optional.empty() : platform.player(playerId);
  }

  @Override
  public MonitorConfiguration monitor(UUID playerId) {
    MonitorConfiguration configuration = monitors.apply(playerId);
    return configuration == null ? MonitoringSettings.active().getMonitorConfiguration() : configuration;
  }

  @Override
  public IncidentSummaryDto incidents() {
    return web.incidentSummary();
  }

  @Override
  public ProfileDtos.State profiler() {
    return web.profiler().state();
  }

  @Override
  public Subscription quits(Consumer<UUID> quit) {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    Optional<PlayerHost> players = platform == null ? Optional.empty() : platform.playerHost();
    return players.map((PlayerHost host) -> host.onQuit((LayMonitorPlayer player) -> quit.accept(player.id())))
        .orElse(Subscription.NONE);
  }
}
