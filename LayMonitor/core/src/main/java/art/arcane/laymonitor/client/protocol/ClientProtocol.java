package art.arcane.laymonitor.client.protocol;

/** Identity of the optional {@code laymonitor:ui} channel. Vanilla clients never register it. */
public final class ClientProtocol {
  public static final String NAMESPACE = "laymonitor";
  public static final String PATH = "ui";
  public static final String CHANNEL = NAMESPACE + ":" + PATH;
  public static final int VERSION = 1;
  /** {@code Hello} with this version withdraws the client. */
  public static final int WITHDRAW = 0;

  private ClientProtocol() {
  }
}
