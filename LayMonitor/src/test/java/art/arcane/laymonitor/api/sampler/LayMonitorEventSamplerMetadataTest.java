package art.arcane.laymonitor.api.sampler;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.content.sampler.SamplerEventTime;
import art.arcane.laymonitor.core.controller.EventController;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LayMonitorEventSamplerMetadataTest {
  @Test
  void aNewEventWindowDoesNotRestampTheCachedValue() {
    EventController controller = Mockito.mock(EventController.class);
    Mockito.when(controller.isMeasuring()).thenReturn(true);
    Mockito.when(controller.getWindowPublishedAtMs()).thenReturn(123L);
    Mockito.when(controller.getWindowSeconds()).thenReturn(1D);
    Mockito.when(controller.getEventTimeMsPerSecond()).thenReturn(12D);
    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      laymonitor.when(() -> LayMonitor.controller(EventController.class)).thenReturn(controller);
      SamplerEventTime sampler = new SamplerEventTime();
      sampler.start();
      Sampler.Reading first = sampler.captureReading();
      Mockito.when(controller.getWindowPublishedAtMs()).thenReturn(456L);
      Mockito.when(controller.getWindowSeconds()).thenReturn(2D);
      Mockito.when(controller.getEventTimeMsPerSecond()).thenReturn(24D);
      Sampler.Reading cached = sampler.captureReading();
      assertEquals(first, cached);
      assertEquals(123L, cached.sampledAtMs());
      assertEquals(1_000L, cached.metadata().windowMs());
    }
  }
}
