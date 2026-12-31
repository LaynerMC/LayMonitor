package art.arcane.laymonitor.core.incident;

public record IncidentLocation(
    String worldId,
    String world,
    int x,
    int y,
    int z
) {
}
