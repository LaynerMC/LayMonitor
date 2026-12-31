package art.arcane.laymonitor.content.PAPI;

import art.arcane.volmlib.util.bukkit.papi.PlaceholderRegistration;

import java.util.logging.Logger;

final class LayMonitorPlaceholderInstaller {
  private LayMonitorPlaceholderInstaller() {
  }

  static boolean install(PlaceholderRegistration registration, LayMonitorPlaceholderSource source, Logger logger) {
    return registration.register(() -> new PapiExpansion(source, logger));
  }
}
