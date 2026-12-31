package art.arcane.laymonitor.api.sampler;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.util.common.scheduling.Ticker;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

class LayMonitorTickedSamplerTest {
  private LayMonitor previous;

  @BeforeEach
  void setUp() {
    previous = LayMonitor.instance;
    LayMonitor plugin = Mockito.mock(LayMonitor.class);
    Mockito.when(plugin.getTicker()).thenReturn(Mockito.mock(Ticker.class));
    LayMonitor.instance = plugin;
  }

  @AfterEach
  void tearDown() {
    LayMonitor.instance = previous;
  }

  @Test
  void activeSamplerPublishesTickedValues() {
    TestSampler sampler = new TestSampler(false);

    Assertions.assertFalse(sampler.captureReading().available());
    sampler.markDemand();
    sampler.onTick();

    Assertions.assertEquals(7D, sampler.sample(), 1.0E-9D);
    Sampler.Reading reading = sampler.captureReading();
    Assertions.assertTrue(reading.available());
    Assertions.assertTrue(reading.sampledAtMs() > 0L);
    Assertions.assertEquals(reading, sampler.captureReading());
  }

  @Test
  void repeatedFailuresAreReportedWithoutLogFlooding() {
    TestSampler sampler = new TestSampler(true);
    sampler.sample();

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      sampler.onTick();
      sampler.onTick();

      laymonitor.verify(() -> LayMonitor.reportError(
          Mockito.eq("Sampler ticked-test failed: IllegalStateException - boom"),
          Mockito.any(Throwable.class)), Mockito.times(1));
    }
  }

  private static final class TestSampler extends LayMonitorTickedSampler {
    private final boolean fail;

    private TestSampler(boolean fail) {
      super("ticked-test", 50L, 4);
      this.fail = fail;
    }

    @Override
    public double onSample() {
      if (fail) {
        throw new IllegalStateException("boom");
      }
      return 7D;
    }

    @Override
    public String formattedValue(double t) {
      return Double.toString(t);
    }

    @Override
    public String formattedSuffix(double t) {
      return "u";
    }
  }
}
