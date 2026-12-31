package art.arcane.laymonitor.util.director;

import art.arcane.laymonitor.api.web.LayMonitorWebServer;
import art.arcane.laymonitor.platform.CommandHost;
import art.arcane.laymonitor.platform.LayMonitorPlatform;
import art.arcane.laymonitor.platform.LayMonitorPlatforms;

import java.util.Optional;

/**
 * The bound platform's command hosts, or the defaults that answer "unavailable" when nothing is bound.
 */
public final class DirectorHosts {
  private DirectorHosts() {
  }

  public static CommandHost command() {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    return platform == null ? CommandHost.NONE : platform.commandHost().orElse(CommandHost.NONE);
  }

  public static Optional<LayMonitorWebServer> webServer() {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    return platform == null ? Optional.empty() : platform.webServer();
  }
}
