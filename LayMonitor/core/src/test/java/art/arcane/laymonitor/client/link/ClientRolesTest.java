package art.arcane.laymonitor.client.link;

import art.arcane.laymonitor.client.protocol.ClientRole;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClientRolesTest {
  @Test
  void resolvesTheHighestHeldRole() {
    assertEquals(Optional.empty(), ClientRoles.resolve((String node) -> false));
    assertEquals(Optional.of(ClientRole.VIEWER), ClientRoles.resolve(Set.of("laymonitor.use")::contains));
    assertEquals(Optional.of(ClientRole.OPERATOR), ClientRoles.resolve(Set.of("laymonitor.use", "laymonitor.client.operator")::contains));
    assertEquals(Optional.of(ClientRole.ADMIN), ClientRoles.resolve((String node) -> true));
    assertEquals(Optional.empty(), ClientRoles.resolve(Set.of("laymonitor.client.admin")::contains));
    assertEquals("client:Steve", ClientRoles.actor("Steve"));
  }

  @Test
  void inertDefaultsAnswerSafely() {
    ClientLinks.reset();
    assertEquals(503, ClientLinks.tunnel().request(Set.of(), "client:x", "GET", "/api/v1/summary", new byte[0]).status());
    assertEquals(false, ClientLinks.link().open(java.util.UUID.randomUUID()));
  }
}
