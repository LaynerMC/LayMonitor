package art.arcane.laymonitor.platform;

import java.util.Iterator;
import java.util.ServiceLoader;

/**
 * Holds the active platform. The platform module binds one at startup. Until then, and after unbind, the first
 * {@link LayMonitorPlatform} service on LayMonitor's own class path stands in, so static facades work during load and in tests.
 */
public final class LayMonitorPlatforms {
  private static volatile LayMonitorPlatform bound;
  private static volatile LayMonitorPlatform fallback;
  private static volatile boolean fallbackResolved;

  private LayMonitorPlatforms() {
  }

  public static synchronized void bind(LayMonitorPlatform platform) {
    if (platform == null) {
      throw new IllegalArgumentException("platform");
    }
    LayMonitorPlatform current = bound;
    if (current != null && current != platform) {
      throw new IllegalStateException("LayMonitor platform is already bound to " + current.platformName());
    }
    bound = platform;
  }

  public static synchronized void unbind() {
    bound = null;
  }

  public static boolean isBound() {
    return bound != null;
  }

  public static LayMonitorPlatform get() {
    LayMonitorPlatform platform = getOrNull();
    if (platform == null) {
      throw new IllegalStateException("No LayMonitor platform is bound");
    }
    return platform;
  }

  public static LayMonitorPlatform getOrNull() {
    LayMonitorPlatform platform = bound;
    return platform != null ? platform : fallback();
  }

  private static LayMonitorPlatform fallback() {
    if (fallbackResolved) {
      return fallback;
    }
    synchronized (LayMonitorPlatforms.class) {
      if (!fallbackResolved) {
        fallback = loadService();
        fallbackResolved = true;
      }
      return fallback;
    }
  }

  private static LayMonitorPlatform loadService() {
    try {
      Iterator<LayMonitorPlatform> services = ServiceLoader.load(LayMonitorPlatform.class, LayMonitorPlatforms.class.getClassLoader()).iterator();
      return services.hasNext() ? services.next() : null;
    } catch (Throwable ignored) {
      return null;
    }
  }
}
