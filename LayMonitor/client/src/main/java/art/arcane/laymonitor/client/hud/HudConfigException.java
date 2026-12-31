package art.arcane.laymonitor.client.hud;

/** A config or layout text that cannot be read. */
public final class HudConfigException extends Exception {
  public HudConfigException(String message) {
    super(message);
  }
}
