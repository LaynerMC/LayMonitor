package art.arcane.laymonitor.api.metric;

import java.util.List;

public interface LayMonitorMetricSource {
  String sourceId();

  List<LayMonitorMetric> metrics();
}
