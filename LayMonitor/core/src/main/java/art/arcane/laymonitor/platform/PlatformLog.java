package art.arcane.laymonitor.platform;

/** Logging through the bound platform; silent when none is bound. */
public final class PlatformLog {
  private PlatformLog() {
  }

  public static void warn(String message) {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    if (platform != null) {
      platform.warn(message);
    }
  }

  public static void warn(String message, Throwable failure) {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    if (platform != null) {
      platform.warn(message, failure);
    }
  }

  public static void reportError(String context, Throwable failure) {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    if (platform != null) {
      platform.reportError(context, failure);
    }
  }
}
