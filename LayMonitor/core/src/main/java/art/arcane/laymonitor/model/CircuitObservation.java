package art.arcane.laymonitor.model;

public record CircuitObservation(
    long circuitId,
    boolean blocked,
    long blockedUntilMs
) {
}
