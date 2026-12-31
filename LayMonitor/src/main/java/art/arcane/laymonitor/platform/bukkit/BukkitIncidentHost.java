package art.arcane.laymonitor.platform.bukkit;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.core.controller.IncidentController;
import art.arcane.laymonitor.core.incident.IncidentRecord;
import art.arcane.laymonitor.platform.IncidentHost;

import java.util.List;

public final class BukkitIncidentHost implements IncidentHost {
  @Override
  public void record(IncidentRecord record) {
    IncidentController controller = LayMonitor.controller(IncidentController.class);
    if (controller != null) {
      controller.record(record);
    }
  }

  @Override
  public List<IncidentRecord> recent(int limit) {
    IncidentController controller = LayMonitor.controller(IncidentController.class);
    return controller == null ? List.of() : controller.recent(limit);
  }
}
