package art.arcane.laymonitor.client.protocol;


/** What a negotiated player may do. The code is the {@code u8 role} of {@code Accept}. */
public enum ClientRole {
  VIEWER(0, ClientCapabilities.HUD | ClientCapabilities.EVENTS | ClientCapabilities.MAPS | ClientCapabilities.SCREENS),
  OPERATOR(1, VIEWER.mask | ClientCapabilities.OPERATE),
  ADMIN(2, OPERATOR.mask | ClientCapabilities.ADMIN);

  private static final ClientRole[] BY_CODE = values();

  private final int code;
  private final int mask;
  ClientRole(int code, int mask) {
    this.code = code;
    this.mask = mask;
  }

  public int code() {
    return code;
  }

  /** The capabilities this role may negotiate. */
  public int mask() {
    return mask;
  }

  public boolean atLeast(ClientRole other) {
    return code >= other.code;
  }

  public static ClientRole byCode(int code) {
    if (code < 0 || code >= BY_CODE.length) {
      throw new IllegalArgumentException("unknown role " + code);
    }
    return BY_CODE[code];
  }
}
