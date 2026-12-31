package art.arcane.laymonitor.api.protect;

import java.util.List;

public interface LayMonitorProtectionProvider {
  List<LayMonitorProtectionRule> rules();

  default String providerId() {
    return getClass().getName();
  }
}
