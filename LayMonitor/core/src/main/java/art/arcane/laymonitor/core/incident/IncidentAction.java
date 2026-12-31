package art.arcane.laymonitor.core.incident;

public record IncidentAction(
    String id,
    String label,
    String status,
    String detail,
    long occurredAtMs
) {
}
