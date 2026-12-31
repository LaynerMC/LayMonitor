package art.arcane.laymonitor.api.feature;

import art.arcane.laymonitor.core.controller.LayMonitorComponents;
import art.arcane.laymonitor.platform.ComponentHost;

import java.util.Optional;
import java.util.Set;

public abstract class LayMonitorCapabilityFeature extends LayMonitorFeature implements CapabilityGatedFeature {
  protected LayMonitorCapabilityFeature(String id) {
    super(id);
  }

  @Override
  public boolean autoRegister() {
    Set<String> required = requiredCapabilities();
    if (required == null || required.isEmpty()) {
      return true;
    }

    Optional<ComponentHost> host = LayMonitorComponents.host();
    for (String capability : required) {
      if (host.isEmpty() || !host.get().isIntegrationInstalled(capability)) {
        return false;
      }
    }

    return true;
  }
}
