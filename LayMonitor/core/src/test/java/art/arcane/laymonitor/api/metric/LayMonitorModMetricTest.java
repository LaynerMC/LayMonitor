package art.arcane.laymonitor.api.metric;

import art.arcane.laymonitor.api.LayMonitorModApi;
import art.arcane.laymonitor.core.integration.ModApiRegistrations;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LayMonitorModMetricTest {
  @Test
  void iconsNormalizeToItemIds() {
    assertEquals("minecraft:clock", LayMonitorModMetric.gauge("pets.live", "Live", "").withIcon("CLOCK").icon());
    assertEquals("petmod:collar", LayMonitorModMetric.gauge("pets.live", "Live", "").withIcon("petmod:collar").icon());
    assertEquals(LayMonitorModMetric.DEFAULT_ICON, LayMonitorModMetric.gauge("pets.live", "Live", "").withIcon("not an item").icon());
  }

  @Test
  void factoriesMatchTheBukkitDefaults() {
    assertEquals(1, LayMonitorModMetric.rate("a.b", "Rate", "/s").decimals());
    assertEquals("%", LayMonitorModMetric.percent("a.b", "Pct").unit());
    assertEquals(2, LayMonitorModMetric.millis("a.b", "Ms").decimals());
    assertEquals(4, LayMonitorModMetric.gauge("a.b", "G", "").withDecimals(9).decimals());
  }

  @Test
  void registrationIsKeyedByModAndReplacesDuplicates() {
    LayMonitorModMetricSource source = new LayMonitorModMetricSource() {
      @Override
      public String sourceId() {
        return "pets";
      }

      @Override
      public List<LayMonitorModMetric> metrics() {
        return List.of(LayMonitorModMetric.gauge("pets.live", "Live", ""));
      }
    };

    assertFalse(LayMonitorModApi.registerMetricSource(" ", source));
    assertTrue(LayMonitorModApi.registerMetricSource("petmod", source));
    assertTrue(LayMonitorModApi.registerMetricSource("petmod", source));
    assertEquals(1, ModApiRegistrations.metricSources().size());
    assertEquals("petmod", ModApiRegistrations.metricSources().get(0).owner());
    assertTrue(LayMonitorModApi.unregisterMetricSource(source));
    assertTrue(ModApiRegistrations.metricSources().isEmpty());
  }
}
