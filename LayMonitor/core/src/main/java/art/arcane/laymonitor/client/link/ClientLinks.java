package art.arcane.laymonitor.client.link;

import java.util.Objects;

/** Holds the bound transport and the session layer it reports to. Both default to inert implementations. */
public final class ClientLinks {
  private static volatile ClientLink link = ClientLink.NONE;
  private static volatile ClientInbound inbound = ClientInbound.NONE;

  private ClientLinks() {
  }

  public static ClientLink link() {
    return link;
  }

  public static void link(ClientLink value) {
    link = Objects.requireNonNull(value, "link");
  }

  public static ClientInbound inbound() {
    return inbound;
  }

  public static void inbound(ClientInbound value) {
    inbound = Objects.requireNonNull(value, "inbound");
  }


  public static void reset() {
    link = ClientLink.NONE;
    inbound = ClientInbound.NONE;
  }
}
