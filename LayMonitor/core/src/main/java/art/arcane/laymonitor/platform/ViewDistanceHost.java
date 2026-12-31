package art.arcane.laymonitor.platform;

/**
 * Server and per-world view and simulation distances, in chunks. Setters run on the server thread.
 */
public interface ViewDistanceHost {
  /**
   * False where worlds cannot have their own distances, such as plain Spigot.
   */
  boolean supportsWorldDistance();

  int serverViewDistance();

  int serverSimulationDistance();

  int viewDistance(LayMonitorWorld world);

  int simulationDistance(LayMonitorWorld world);

  void setViewDistance(LayMonitorWorld world, int distance);

  void setSimulationDistance(LayMonitorWorld world, int distance);
}
