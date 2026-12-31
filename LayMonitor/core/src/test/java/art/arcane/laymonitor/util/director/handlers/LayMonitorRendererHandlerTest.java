package art.arcane.laymonitor.util.director.handlers;

import art.arcane.laymonitor.platform.CommandTargets;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LayMonitorRendererHandlerTest {
  private static final List<CommandTargets.LayMonitorRenderer> OPTIONS = List.of(
      new CommandTargets.LayMonitorRenderer("sampler-tps"),
      new CommandTargets.LayMonitorRenderer("sampler-tps-graph"),
      new CommandTargets.LayMonitorRenderer("chunk-heatmap"),
      new CommandTargets.LayMonitorRenderer("owner-cost"));

  @Test
  void exactIdWinsOverLongerIdsWithTheSamePrefix() {
    assertEquals("sampler-tps", LayMonitorRendererHandler.pick(OPTIONS, "SAMPLER-TPS").getId());
  }

  @Test
  void aUniquePrefixOrFragmentPicksThatRenderer() {
    assertEquals("chunk-heatmap", LayMonitorRendererHandler.pick(OPTIONS, "chunk").getId());
    assertEquals("owner-cost", LayMonitorRendererHandler.pick(OPTIONS, "cost").getId());
  }

  @Test
  void ambiguousOrMissingInputPicksNothing() {
    assertNull(LayMonitorRendererHandler.pick(OPTIONS, "sampler"));
    assertNull(LayMonitorRendererHandler.pick(OPTIONS, "nothing"));
    assertNull(LayMonitorRendererHandler.pick(OPTIONS, ""));
  }
}
