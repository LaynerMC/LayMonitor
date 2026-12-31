package art.arcane.laymonitor.content.sampler;

import art.arcane.laymonitor.core.controller.SampleController;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.sampler.Sampler;
import art.arcane.laymonitor.core.controller.ObserverController;
import art.arcane.laymonitor.model.CostSnapshot;
import art.arcane.laymonitor.util.common.scheduling.J;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

class SamplerTopCostSnapshotTest {
  @Test
  void topSamplersReadThePublishedSnapshotWithoutAMainThreadHop() {
    ObserverController observer = Mockito.mock(ObserverController.class);
    Mockito.when(observer.costSnapshot()).thenReturn(new CostSnapshot(100D, 25D, 60D, null));
    Sampler tickTime = Mockito.mock(Sampler.class);
    Mockito.when(tickTime.sample()).thenReturn(40D);

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class);
         MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      laymonitor.when(() -> LayMonitor.controller(ObserverController.class)).thenReturn(observer);
      SampleController samplers = Mockito.mock(SampleController.class);
      Mockito.when(samplers.getSampler(SamplerTickTime.ID)).thenReturn(tickTime);
      laymonitor.when(() -> LayMonitor.controller(SampleController.class)).thenReturn(samplers);

      Assertions.assertEquals(10D, new SamplerTopChunkCost().onSample(), 1.0E-9D);
      Assertions.assertEquals(24D, new SamplerTopWorldMSPT().onSample(), 1.0E-9D);
      scheduling.verify(() -> J.s(Mockito.any(Runnable.class)), Mockito.never());
    }
  }

  @Test
  void topSamplersReadZeroWhenNothingIsCharged() {
    ObserverController observer = Mockito.mock(ObserverController.class);
    Mockito.when(observer.costSnapshot()).thenReturn(CostSnapshot.EMPTY);
    Sampler tickTime = Mockito.mock(Sampler.class);
    Mockito.when(tickTime.sample()).thenReturn(40D);

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class);
         MockedStatic<J> ignored = Mockito.mockStatic(J.class)) {
      laymonitor.when(() -> LayMonitor.controller(ObserverController.class)).thenReturn(observer);
      SampleController samplers = Mockito.mock(SampleController.class);
      Mockito.when(samplers.getSampler(SamplerTickTime.ID)).thenReturn(tickTime);
      laymonitor.when(() -> LayMonitor.controller(SampleController.class)).thenReturn(samplers);

      Assertions.assertEquals(0D, new SamplerTopChunkCost().onSample());
      Assertions.assertEquals(0D, new SamplerTopWorldMSPT().onSample());
    }
  }

  @Test
  void onlyTheEntitiesSamplerIsAChunkGauge() {
    Assertions.assertTrue(new SamplerEntities().isChunkGauge());
    Assertions.assertFalse(new SamplerPhysicsUpdates().isChunkGauge());
  }
}
