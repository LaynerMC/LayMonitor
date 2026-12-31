package art.arcane.laymonitor.core.integration;

import art.arcane.laymonitor.api.metric.LayMonitorMetrics;
import art.arcane.laymonitor.api.metric.LayMonitorModMetric;
import art.arcane.laymonitor.api.metric.LayMonitorModMetricSource;
import art.arcane.laymonitor.api.sampler.Sampler;
import art.arcane.laymonitor.api.sampler.SamplerHosts;
import art.arcane.laymonitor.core.controller.SampleController;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModMetricSourceRegistryTest {
  @Test
  void modSourceBecomesASamplerAndAcceptsPublishedValues() {
    LayMonitorModMetricSource source = new LayMonitorModMetricSource() {
      @Override
      public String sourceId() {
        return "pets";
      }

      @Override
      public List<LayMonitorModMetric> metrics() {
        return List.of(LayMonitorModMetric.gauge("pets.live", "Live Pets", "").withIcon("minecraft:bone"));
      }
    };
    SampleController samples = Mockito.mock(SampleController.class);
    Mockito.when(samples.registerSampler(Mockito.any())).thenReturn(true);
    ThirdPartyMetricRegistry registry = new ThirdPartyMetricRegistry(
        () -> List.of(new ThirdPartyMetricRegistry.Registration(source, "petmod")));

    try (MockedStatic<SamplerHosts> hosts = Mockito.mockStatic(SamplerHosts.class)) {
      hosts.when(SamplerHosts::sampleController).thenReturn(samples);
      registry.install();
      assertFalse(LayMonitorMetrics.accepting("pets"));

      assertEquals(1, registry.reconcile(1_000L));

      ArgumentCaptor<Sampler> registered = ArgumentCaptor.forClass(Sampler.class);
      Mockito.verify(samples).registerSampler(registered.capture());
      assertEquals("minecraft:bone", registered.getValue().getIcon());
      assertTrue(LayMonitorMetrics.accepting("pets"));
      assertTrue(LayMonitorMetrics.publish("pets", "pets.live", 7D));
      assertEquals(7D, registry.store().valueOr("pets.live", 0D, System.currentTimeMillis()));
    } finally {
      registry.uninstall();
    }
  }
}
