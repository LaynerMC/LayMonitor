package art.arcane.laymonitor.core.history;

import java.util.List;

public record HistoryQuerySeries(
    String id,
    String name,
    String suffix,
    List<HistoryPoint> points
) {
}
