package art.arcane.laymonitor.platform;

import java.util.UUID;

/**
 * Opaque handle to a loaded world. {@link #handle()} is the platform's own world object and is only meaningful to
 * the platform module that produced it.
 */
public interface LayMonitorWorld {
  UUID id();

  String name();

  Object handle();
}
