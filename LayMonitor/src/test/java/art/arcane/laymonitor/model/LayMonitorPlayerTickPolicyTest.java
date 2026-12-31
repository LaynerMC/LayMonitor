package art.arcane.laymonitor.model;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class LayMonitorPlayerTickPolicyTest {
  @Test
  void activeRuntimeSleepsOnlyAfterIdleDelay() {
    Assertions.assertFalse(LayMonitorPlayer.shouldUseInactiveRate(11_000L, 1_000L, 50L));
    Assertions.assertTrue(LayMonitorPlayer.shouldUseInactiveRate(11_001L, 1_000L, 50L));
  }

  @Test
  void inactiveRuntimeDoesNotReapplySleepRate() {
    Assertions.assertFalse(LayMonitorPlayer.shouldUseInactiveRate(30_000L, 1_000L, 1_000L));
  }
}
