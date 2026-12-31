package art.arcane.laymonitor.util.common.scheduling;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.model.LayMonitorConfiguration;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.lang.reflect.Method;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

class TickerSlowTickWarningTest {
  @Test
  void offModeSuppressesSlowTickWarnings() throws Exception {
    LayMonitorConfiguration configuration = new LayMonitorConfiguration();
    configuration.setSlowTickLogMode(LayMonitorConfiguration.SlowTickLogMode.OFF);
    Ticked ticked = slowTickedTask();
    Ticker ticker = new Ticker(Runnable::run);

    try (MockedStatic<LayMonitorConfiguration> laymonitorConfiguration = Mockito.mockStatic(LayMonitorConfiguration.class);
         MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      laymonitorConfiguration.when(LayMonitorConfiguration::get).thenReturn(configuration);

      invokeSlowTickWarning(ticker, ticked);

      laymonitor.verifyNoInteractions();
    } finally {
      ticker.close();
    }
  }

  @Test
  void blameModeStillEmitsSlowTickWarnings() throws Exception {
    LayMonitorConfiguration configuration = new LayMonitorConfiguration();
    configuration.setSlowTickLogMode(LayMonitorConfiguration.SlowTickLogMode.BLAME);
    Ticked ticked = slowTickedTask();
    Ticker ticker = new Ticker(Runnable::run);

    try (MockedStatic<LayMonitorConfiguration> laymonitorConfiguration = Mockito.mockStatic(LayMonitorConfiguration.class);
         MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      laymonitorConfiguration.when(LayMonitorConfiguration::get).thenReturn(configuration);

      invokeSlowTickWarning(ticker, ticked);

      laymonitor.verify(() -> LayMonitor.warn(Mockito.contains("Slow tick [HIGH]: controller:hotload")));
      laymonitor.verify(() -> LayMonitor.warn(Mockito.contains("serverMSPT=unavailable serverImpact=unknown")));
    } finally {
      ticker.close();
    }
  }

  @Test
  void offModeClearsPriorWarningThrottleState() throws Exception {
    LayMonitorConfiguration configuration = new LayMonitorConfiguration();
    Ticked ticked = slowTickedTask();
    Ticker ticker = new Ticker(Runnable::run);

    try (MockedStatic<LayMonitorConfiguration> laymonitorConfiguration = Mockito.mockStatic(LayMonitorConfiguration.class);
         MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      laymonitorConfiguration.when(LayMonitorConfiguration::get).thenReturn(configuration);

      invokeSlowTickWarning(ticker, ticked);
      configuration.setSlowTickLogMode(LayMonitorConfiguration.SlowTickLogMode.OFF);
      invokeSlowTickWarning(ticker, ticked);
      configuration.setSlowTickLogMode(LayMonitorConfiguration.SlowTickLogMode.BLAME);
      invokeSlowTickWarning(ticker, ticked);

      laymonitor.verify(() -> LayMonitor.warn(Mockito.contains("Slow tick [HIGH]: controller:hotload")), times(2));
    } finally {
      ticker.close();
    }
  }

  private Ticked slowTickedTask() {
    Ticked ticked = mock(Ticked.class);
    when(ticked.getTgroup()).thenReturn("laymonitor");
    when(ticked.getTid()).thenReturn("hotload");
    when(ticked.getTinterval()).thenReturn(500L);
    when(ticked.getAge()).thenReturn(1000L);
    return ticked;
  }

  private void invokeSlowTickWarning(Ticker ticker, Ticked ticked) throws Exception {
    Class<?> snapshotType = Class.forName(Ticker.class.getName() + "$SlowTickSnapshot");
    Method method = Ticker.class.getDeclaredMethod("warnSlowTick", Ticked.class, long.class, snapshotType);
    method.setAccessible(true);
    method.invoke(ticker, ticked, 126L, null);
  }
}
