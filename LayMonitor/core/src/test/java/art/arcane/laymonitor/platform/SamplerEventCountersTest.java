package art.arcane.laymonitor.platform;

import art.arcane.laymonitor.platform.SamplerEventCounters.Counter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;

class SamplerEventCountersTest {
    @Test
    void countersWithoutListenersAreInactiveAndCountSafely() {
        SamplerEventCounters counters = SamplerEventCounters.get();
        for (Counter counter : Counter.values()) {
            assertFalse(counters.isActive(counter));
            assertDoesNotThrow(() -> counters.count(counter, null));
        }
    }
}
