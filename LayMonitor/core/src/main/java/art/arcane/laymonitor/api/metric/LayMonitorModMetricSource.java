package art.arcane.laymonitor.api.metric;

import java.util.List;

/**
 * A mod's metric declaration, registered with {@code LayMonitorModApi.registerMetricSource}. LayMonitor calls {@link #metrics}
 * on the server thread about once a minute; values arrive through {@link LayMonitorMetrics#publish}.
 */
public interface LayMonitorModMetricSource {
  String sourceId();

  List<LayMonitorModMetric> metrics();
}
