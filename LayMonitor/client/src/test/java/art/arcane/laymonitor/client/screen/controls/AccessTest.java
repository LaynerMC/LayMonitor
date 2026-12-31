package art.arcane.laymonitor.client.screen.controls;

import art.arcane.laymonitor.telemetry.dto.ActionDescriptorDto;
import art.arcane.laymonitor.client.data.Access;
import art.arcane.laymonitor.client.protocol.ClientRole;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccessTest {
  @Test
  void rolesMatchTheServerScopes() {
    ActionDescriptorDto safe = new ActionDescriptorDto();
    ActionDescriptorDto destructive = new ActionDescriptorDto();
    destructive.destructive = true;
    assertFalse(Access.operate(ClientRole.VIEWER));
    assertFalse(Access.run(ClientRole.VIEWER, safe));
    assertTrue(Access.operate(ClientRole.OPERATOR));
    assertTrue(Access.run(ClientRole.OPERATOR, safe));
    assertFalse(Access.run(ClientRole.OPERATOR, destructive));
    assertFalse(Access.admin(ClientRole.OPERATOR));
    assertTrue(Access.run(ClientRole.ADMIN, destructive));
    assertTrue(Access.admin(ClientRole.ADMIN));
  }
}
