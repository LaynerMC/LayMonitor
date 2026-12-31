package art.arcane.laymonitor.client.link;

import art.arcane.laymonitor.client.protocol.ClientRole;

import java.util.Optional;
import java.util.function.Predicate;

/** Maps permissions to a {@link ClientRole}. Re-evaluate on every request; permissions change at runtime. */
public final class ClientRoles {
  public static final String VIEWER_PERMISSION = "laymonitor.use";
  public static final String OPERATOR_PERMISSION = "laymonitor.client.operator";
  public static final String ADMIN_PERMISSION = "laymonitor.client.admin";

  private ClientRoles() {
  }

  /** The highest role the player holds, or empty when they may not use the client at all. */
  public static Optional<ClientRole> resolve(Predicate<String> hasPermission) {
    if (!hasPermission.test(VIEWER_PERMISSION)) {
      return Optional.empty();
    }
    if (hasPermission.test(ADMIN_PERMISSION)) {
      return Optional.of(ClientRole.ADMIN);
    }
    if (hasPermission.test(OPERATOR_PERMISSION)) {
      return Optional.of(ClientRole.OPERATOR);
    }
    return Optional.of(ClientRole.VIEWER);
  }

  /** The audit actor of a client request. */
  public static String actor(String playerName) {
    return "client:" + playerName;
  }
}
