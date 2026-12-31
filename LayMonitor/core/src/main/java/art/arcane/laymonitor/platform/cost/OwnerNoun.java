package art.arcane.laymonitor.platform.cost;

import art.arcane.laymonitor.platform.LayMonitorPlatform;
import art.arcane.laymonitor.platform.LayMonitorPlatforms;

/**
 * Picks the plugin or mod variant of owner-facing text for the running platform.
 */
public final class OwnerNoun {
  public static final String MOD = "mod";

  private OwnerNoun() {
  }

  public static boolean modded() {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    return platform != null && MOD.equals(platform.ownerNoun());
  }

  public static <T> T pick(T pluginVariant, T modVariant) {
    return modded() ? modVariant : pluginVariant;
  }
}
