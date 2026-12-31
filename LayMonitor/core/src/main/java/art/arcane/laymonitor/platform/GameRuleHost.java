package art.arcane.laymonitor.platform;

public interface GameRuleHost {
  /**
   * The world's random tick speed game rule; null when it cannot be read. Server thread.
   */
  Integer randomTickSpeed(LayMonitorWorld world);

  /**
   * Sets the world's random tick speed game rule; false when the value was refused. Server thread.
   */
  boolean setRandomTickSpeed(LayMonitorWorld world, int value);
}
