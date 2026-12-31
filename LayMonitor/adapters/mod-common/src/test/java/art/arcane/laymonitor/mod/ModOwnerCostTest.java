package art.arcane.laymonitor.mod;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModOwnerCostTest {
    @Test
    void laymonitorAndBlankOwnersGetNoSamplerLikeBukkit() {
        assertTrue(ModOwnerCost.sampled(LayMonitorModRuntime.ID));
        assertFalse(ModOwnerCost.sampled(""));
        assertTrue(ModOwnerCost.sampled("minecraft"));
        assertTrue(ModOwnerCost.sampled("forge"));
    }
}
