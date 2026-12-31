package art.arcane.laymonitor.proxy.bungee;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LayMonitorLineTest {
  @Test
  void permittedPlayersRunLayMonitorOnTheProxy() {
    assertEquals(LayMonitorLine.Route.PROXY, LayMonitorLine.route("/laymonitor monitor", true));
    assertEquals(LayMonitorLine.Route.PROXY, LayMonitorLine.route("/RE", true));
  }

  @Test
  void unpermittedPlayersReachTheBackend() {
    assertEquals(LayMonitorLine.Route.BACKEND, LayMonitorLine.route("/laymonitor environment info", false));
    assertEquals(LayMonitorLine.Route.BACKEND, LayMonitorLine.route("/re ", false));
  }

  @Test
  void otherLinesAreLeftAlone() {
    assertEquals(LayMonitorLine.Route.IGNORE, LayMonitorLine.route("laymonitor", true));
    assertEquals(LayMonitorLine.Route.IGNORE, LayMonitorLine.route("/laymonitoror", true));
    assertEquals(LayMonitorLine.Route.IGNORE, LayMonitorLine.route("/server lobby", false));
    assertEquals(LayMonitorLine.Route.IGNORE, LayMonitorLine.route("/", true));
    assertEquals(LayMonitorLine.Route.IGNORE, LayMonitorLine.route(" /laymonitor", true));
    assertEquals(LayMonitorLine.Route.IGNORE, LayMonitorLine.route(null, true));
  }

  @Test
  void argumentsKeepTheTrailingEmptyWord() {
    LayMonitorLine line = LayMonitorLine.parse("/LayMonitor network ").orElseThrow();
    assertEquals("laymonitor", line.label());
    assertArrayEquals(new String[]{"network", ""}, line.args());
    assertTrue(line.completesArguments());
  }

  @Test
  void aBareLabelHasNoArguments() {
    LayMonitorLine line = LayMonitorLine.parse("/re").orElseThrow();
    assertEquals(0, line.args().length);
    assertFalse(line.completesArguments());
  }
}
