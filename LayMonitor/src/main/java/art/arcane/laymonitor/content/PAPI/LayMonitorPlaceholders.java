package art.arcane.laymonitor.content.PAPI;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.volmlib.util.bukkit.papi.PlaceholderRegistration;

import java.util.Objects;
import java.util.logging.Logger;

public final class LayMonitorPlaceholders {
  private final Logger logger;
  private final LayMonitorPlaceholderSource source;
  private final PlaceholderRegistration registration;
  private volatile LayMonitorPlaceholderPublisher publisher;

  public LayMonitorPlaceholders(Logger logger) {
    this.logger = Objects.requireNonNull(logger, "logger");
    this.source = new LayMonitorPlaceholderSource();
    this.registration = new PlaceholderRegistration(logger);
  }

  public LayMonitorPlaceholderSource source() {
    return source;
  }

  public boolean isRegistered() {
    return registration.isRegistered();
  }

  public boolean start() {
    if (!PlaceholderRegistration.isPlaceholderApiEnabled()) {
      return false;
    }

    LayMonitorPlaceholderPublisher started = new LayMonitorPlaceholderPublisher(source);
    publisher = started;
    LayMonitor.instance.registerListener(started);
    started.seedOnlinePlayers();

    if (!LayMonitorPlaceholderInstaller.install(registration, source, logger)) {
      stop();
      return false;
    }

    return true;
  }

  public void stop() {
    registration.unregister();
    LayMonitorPlaceholderPublisher running = publisher;
    publisher = null;

    if (running != null) {
      if (LayMonitor.instance != null) {
        LayMonitor.instance.unregisterListener(running);
      }

      running.unregister();
    }

    source.clear();
  }
}
