package art.arcane.laymonitor.core.controller;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.sampler.Sampler;
import art.arcane.laymonitor.content.sampler.SamplerEventTime;
import art.arcane.laymonitor.core.history.MetricSnapshot;
import art.arcane.laymonitor.core.history.MetricSnapshotValue;
import art.arcane.laymonitor.core.plugincost.SamplerPluginCost;
import art.arcane.laymonitor.platform.cost.OwnerCostMode;
import art.arcane.laymonitor.util.common.scheduling.J;
import art.arcane.laymonitor.util.common.scheduling.Ticker;
import art.arcane.volmlib.util.scheduling.FoliaScheduler;
import org.bukkit.Bukkit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.List;

class HistoryCaptureActivityTest {
  private LayMonitor previous;
  private MockedStatic<LayMonitor> laymonitor;
  private MockedStatic<J> scheduling;
  private MockedStatic<Bukkit> bukkit;
  private MockedStatic<FoliaScheduler> global;
  private EventController controller;
  private SamplerEventTime sampler;
  private HistoryController history;

  @BeforeEach
  void setUp() {
    previous = LayMonitor.instance;
    LayMonitor plugin = Mockito.mock(LayMonitor.class);
    Mockito.when(plugin.getTicker()).thenReturn(Mockito.mock(Ticker.class));
    LayMonitor.instance = plugin;
    laymonitor = Mockito.mockStatic(LayMonitor.class);
    scheduling = Mockito.mockStatic(J.class);
    bukkit = Mockito.mockStatic(Bukkit.class);
    global = Mockito.mockStatic(FoliaScheduler.class);
    scheduling.when(J::isFoliaThreading).thenReturn(false);
    bukkit.when(Bukkit::isPrimaryThread).thenReturn(true);
    controller = new EventController();
    controller.setInstrumentation(OwnerCostMode.ON_DEMAND);
    laymonitor.when(() -> LayMonitor.controller(EventController.class)).thenReturn(controller);
    controller.start();
    sampler = new SamplerEventTime();
    sampler.start();
    history = new HistoryController();
  }

  @AfterEach
  void tearDown() {
    global.close();
    bukkit.close();
    scheduling.close();
    laymonitor.close();
    LayMonitor.instance = previous;
  }

  @Test
  void registryOrderingRefreshesForReplacementAndRemoval() {
    Sampler first = Mockito.mock(Sampler.class);
    Mockito.when(first.getId()).thenReturn("dynamic");
    Mockito.when(first.getName()).thenReturn("First");
    Mockito.when(first.captureReading()).thenReturn(new Sampler.Reading(1D, 1L, true, Sampler.Metadata.UNKNOWN, ""));
    Sampler replacement = Mockito.mock(Sampler.class);
    Mockito.when(replacement.getId()).thenReturn("dynamic");
    Mockito.when(replacement.getName()).thenReturn("Replacement");
    Mockito.when(replacement.captureReading()).thenReturn(new Sampler.Reading(2D, 2L, true, Sampler.Metadata.UNKNOWN, ""));

    Assertions.assertEquals("First", history.captureSnapshot(List.of(first, sampler), 1L).value("dynamic").name());
    Assertions.assertEquals("Replacement", history.captureSnapshot(List.of(sampler, replacement), 2L).value("dynamic").name());
    Assertions.assertNull(history.captureSnapshot(List.of(sampler), 3L).value("dynamic"));
    Mockito.verify(first, Mockito.times(1)).captureReading();
    Mockito.verify(replacement, Mockito.times(1)).captureReading();
  }

  @Test
  void captureDoesNotMarkEventActivityAndRecordsUnavailableAsAGap() {
    MetricSnapshot snapshot = history.captureSnapshot(List.of(sampler), System.currentTimeMillis());

    MetricSnapshotValue value = snapshot.value(SamplerEventTime.ID);
    Assertions.assertNotNull(value);
    Assertions.assertFalse(value.available());
    Assertions.assertEquals(0D, value.value());
    Assertions.assertEquals(0L, controller.getLastSamplerActivity());
    Assertions.assertFalse(controller.isSpiesInjected());
    Assertions.assertEquals(1, history.getUnavailableSamplerCount());
    Assertions.assertEquals(0, history.getAvailableSamplerCount());
  }

  @Test
  void directConsumerReadMarksEventActivity() {
    sampler.sample();

    Assertions.assertTrue(controller.getLastSamplerActivity() > 0L);
    Assertions.assertTrue(controller.isSpiesInjected());
  }

  @Test
  void captureMarksEventActivityWhileALiveViewerIsAttached() {
    history.latestObserved();

    history.captureSnapshot(List.of(sampler), System.currentTimeMillis());

    Assertions.assertTrue(controller.getLastSamplerActivity() > 0L);
  }

  @Test
  void captureAfterMeasurementStartsDoesNotRecordACachedZero() {
    SamplerPluginCost pluginCost = new SamplerPluginCost("MeasuredPlugin");
    pluginCost.start();
    history.captureSnapshot(List.of(sampler, pluginCost), System.currentTimeMillis());
    Assertions.assertFalse(controller.isMeasuring());

    controller.setInstrumentation(OwnerCostMode.ALWAYS);
    controller.onTick();
    controller.onTick();
    Assertions.assertTrue(controller.isMeasuring());

    MetricSnapshot snapshot = history.captureSnapshot(List.of(sampler, pluginCost), System.currentTimeMillis());

    MetricSnapshotValue eventTime = snapshot.value(SamplerEventTime.ID);
    MetricSnapshotValue cost = snapshot.value(pluginCost.getId());
    Assertions.assertNotNull(eventTime);
    Assertions.assertNotNull(cost);
    Assertions.assertFalse(eventTime.available(), "a value cached before measurement started must stay a gap");
    Assertions.assertFalse(cost.available(), "a value cached before measurement started must stay a gap");
  }

  @Test
  void captureRecordsAvailableValuesOnceAWindowIsPublished() {
    controller.setInstrumentation(OwnerCostMode.ALWAYS);
    controller.onTick();
    controller.onTick();
    Assertions.assertTrue(controller.isMeasuring());

    MetricSnapshot snapshot = history.captureSnapshot(List.of(sampler), System.currentTimeMillis());

    MetricSnapshotValue value = snapshot.value(SamplerEventTime.ID);
    Assertions.assertNotNull(value);
    Assertions.assertTrue(value.available());
    Assertions.assertEquals(0L, controller.getLastSamplerActivity());
  }
}
