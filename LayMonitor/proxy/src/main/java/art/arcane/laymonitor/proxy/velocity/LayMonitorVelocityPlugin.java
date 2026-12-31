package art.arcane.laymonitor.proxy.velocity;

import art.arcane.laymonitor.proxy.ProxyLibraries;
import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Velocity entry point. Loads LayMonitor's libraries, then runs LayMonitor for the proxy and every server behind it. */
public final class LayMonitorVelocityPlugin {
  private static final Logger LOGGER = Logger.getLogger("LayMonitor");
  private final ProxyServer proxy;
  private final Path dataDirectory;
  private VelocityLayMonitor laymonitor;

  @Inject
  public LayMonitorVelocityPlugin(ProxyServer proxy, @DataDirectory Path dataDirectory) {
    this.proxy = proxy;
    this.dataDirectory = dataDirectory;
  }

  @Subscribe
  public void onInitialize(ProxyInitializeEvent event) {
    try {
      ProxyLibraries.load(dataDirectory, url -> {
        try {
          proxy.getPluginManager().addToClasspath(this, Path.of(url.toURI()));
        } catch (URISyntaxException invalid) {
          throw new IllegalArgumentException(invalid);
        }
      }, LOGGER);
      laymonitor = new VelocityLayMonitor(proxy, this, dataDirectory, LOGGER);
      laymonitor.start();
    } catch (RuntimeException | LinkageError failure) {
      LOGGER.log(Level.SEVERE, "LayMonitor could not start on Velocity", failure);
    }
  }

  @Subscribe
  public void onShutdown(ProxyShutdownEvent event) {
    if (laymonitor != null) {
      laymonitor.stop();
      laymonitor = null;
    }
  }
}
