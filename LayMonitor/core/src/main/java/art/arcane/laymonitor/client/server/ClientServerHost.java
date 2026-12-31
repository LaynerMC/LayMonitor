package art.arcane.laymonitor.client.server;

import art.arcane.laymonitor.api.monitor.configuration.MonitorConfiguration;
import art.arcane.laymonitor.api.web.WebConfiguration;
import art.arcane.laymonitor.api.web.dto.IncidentSummaryDto;
import art.arcane.laymonitor.api.web.profiler.ProfileDtos;
import art.arcane.laymonitor.client.link.ApiTunnel;
import art.arcane.laymonitor.platform.LayMonitorPlayer;
import art.arcane.laymonitor.platform.Subscription;
import art.arcane.laymonitor.platform.WebMetricsSource;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/** What the client service reads from the server it runs on. Every method may be called off the server thread. */
public interface ClientServerHost {
  WebConfiguration.Client config();

  String serverName();

  String platform();

  /** {@code Mod} or {@code Plugin}. */
  String ownerNoun();

  String laymonitorVersion();

  WebMetricsSource metrics();

  ApiTunnel tunnel();

  Optional<LayMonitorPlayer> player(UUID playerId);

  /** The player's monitor groups as their action bar monitor shows them. */
  MonitorConfiguration monitor(UUID playerId);

  IncidentSummaryDto incidents();

  ProfileDtos.State profiler();

  /** Calls {@code quit} with each player who leaves; {@link Subscription#NONE} where the platform reports no quits. */
  Subscription quits(Consumer<UUID> quit);
}
