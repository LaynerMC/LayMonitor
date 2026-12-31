package art.arcane.laymonitor.api.protect;

import java.util.List;

/** A mod's standing protection rules, registered with {@code LayMonitorModApi.registerProtectionProvider}. */
public interface LayMonitorModProtectionProvider {
  List<LayMonitorModProtectionRule> rules();

  default String providerId() {
    return getClass().getName();
  }
}
