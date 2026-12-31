package art.arcane.laymonitor.api.protect.internal;

import art.arcane.laymonitor.api.protect.LayMonitorProtectionRule;

import java.util.List;
import java.util.Objects;

public record ProtectionDeclaration(String providerId, String pluginName, List<LayMonitorProtectionRule> rules) {
  public ProtectionDeclaration {
    Objects.requireNonNull(providerId, "providerId");
    pluginName = pluginName == null ? "" : pluginName;
    rules = rules == null ? List.of() : List.copyOf(rules);
  }
}
