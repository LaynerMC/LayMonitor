package art.arcane.laymonitor.content.feature;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.sampler.Sampler;
import art.arcane.laymonitor.content.sampler.SamplerTickTime;
import art.arcane.laymonitor.core.controller.SampleController;
import art.arcane.laymonitor.util.common.scheduling.J;
import org.bukkit.Bukkit;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

class RecurringScanSingleFlightTest {
  static {
    if (LayMonitor.instance == null) {
      LayMonitor laymonitor = Mockito.mock(LayMonitor.class);
      Mockito.when(laymonitor.getName()).thenReturn("laymonitor");
      Mockito.when(laymonitor.namespace()).thenReturn("laymonitor");
      LayMonitor.instance = laymonitor;
    }
  }

  @Test
  void adaptiveSleepKeepsOnlyOnePendingScan() {
    FeatureAdaptiveEntitySleep feature = new FeatureAdaptiveEntitySleep();
    feature.onActivate();
    assertSinglePendingFeatureScan(feature::onTick);
    feature.onDeactivate();
  }

  @Test
  void dynamicActivationRangeKeepsOnlyOnePendingScan() {
    FeatureDynamicActivationRange feature = new FeatureDynamicActivationRange();
    feature.onActivate();
    assertSinglePendingFeatureScan(feature::onTick);
    feature.onDeactivate();
  }

  @Test
  void pathfinderBudgetKeepsOnlyOnePendingScan() throws Exception {
    FeaturePathfinderBudget feature = new FeaturePathfinderBudget();
    Field bridgesAvailable = FeaturePathfinderBudget.class.getDeclaredField("bridgesAvailable");
    bridgesAvailable.setAccessible(true);
    bridgesAvailable.setBoolean(feature, true);
    Field active = FeaturePathfinderBudget.class.getDeclaredField("active");
    active.setAccessible(true);
    active.setBoolean(feature, true);
    assertSinglePendingFeatureScan(feature::onTick);
  }

  @Test
  void itemBackpressureKeepsOnlyOnePendingScan() {
    FeatureItemBackpressure feature = new FeatureItemBackpressure();
    feature.onActivate();
    assertSinglePendingFeatureScan(feature::onTick);
  }

  @Test
  void hopperIndexKeepsOnePendingJobPerReconciliationType() {
    FeatureHopperItemIndex feature = new FeatureHopperItemIndex();
    List<Runnable> queued = new ArrayList<>();

    try (MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      captureQueuedJobs(scheduling, queued);

      feature.onTick();
      feature.onTick();

      Assertions.assertEquals(2, queued.size());
      queued.forEach(Runnable::run);
      feature.onTick();
      Assertions.assertEquals(4, queued.size());
    }
  }

  @Test
  void hopperIndexFoliaReconciliationAvoidsGlobalEntityLookups() {
    FeatureHopperItemIndex feature = new FeatureHopperItemIndex();

    try (MockedStatic<J> scheduling = Mockito.mockStatic(J.class);
         MockedStatic<Bukkit> bukkit = Mockito.mockStatic(Bukkit.class)) {
      scheduling.when(J::isFoliaThreading).thenReturn(true);

      feature.onActivate();
      feature.onTick();

      scheduling.verify(() -> J.s(Mockito.any(Runnable.class)), Mockito.never());
      bukkit.verify(() -> Bukkit.getEntity(Mockito.any(UUID.class)), Mockito.never());
      feature.onDeactivate();
    }
  }

  private static void assertSinglePendingFeatureScan(Runnable tick) {
    Sampler sampler = Mockito.mock(Sampler.class);
    List<Runnable> queued = new ArrayList<>();
    Mockito.when(sampler.sample()).thenReturn(40D);

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class);
         MockedStatic<J> scheduling = Mockito.mockStatic(J.class);
         MockedStatic<Bukkit> bukkit = Mockito.mockStatic(Bukkit.class)) {
      laymonitor.when(() -> LayMonitor.sampler(SamplerTickTime.ID)).thenReturn(sampler);
      laymonitor.when(() -> LayMonitor.controller(SampleController.class)).thenReturn(samples(sampler));
      captureQueuedJobs(scheduling, queued);
      bukkit.when(Bukkit::getWorlds).thenReturn(List.of());

      tick.run();
      tick.run();

      Assertions.assertEquals(1, queued.size());
      queued.getFirst().run();
      tick.run();
      Assertions.assertEquals(2, queued.size());
    }
  }

  private static SampleController samples(Sampler sampler) {
    return Mockito.mock(SampleController.class, invocation ->
        "getSampler".equals(invocation.getMethod().getName()) && SamplerTickTime.ID.equals(invocation.getArgument(0))
            ? sampler
            : Mockito.RETURNS_DEFAULTS.answer(invocation));
  }

  private static void captureQueuedJobs(MockedStatic<J> scheduling, List<Runnable> queued) {
    scheduling.when(J::isFoliaThreading).thenReturn(false);
    scheduling.when(() -> J.s(Mockito.any(Runnable.class))).thenAnswer(invocation -> {
      queued.add(invocation.getArgument(0));
      return null;
    });
  }
}
