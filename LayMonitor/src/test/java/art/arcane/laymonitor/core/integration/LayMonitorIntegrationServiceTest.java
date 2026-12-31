package art.arcane.laymonitor.core.integration;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.model.LayMonitorConfiguration;
import org.bukkit.Bukkit;
import org.bukkit.plugin.ServicesManager;
import art.arcane.laymonitor.api.metric.internal.MetricInstaller;
import art.arcane.volmlib.integration.IntegrationMetricDescriptor;
import art.arcane.volmlib.integration.IntegrationMetricSample;
import art.arcane.volmlib.integration.IntegrationMetricSnapshot;
import art.arcane.volmlib.integration.IntegrationSnapshotProvider;
import art.arcane.laymonitor.api.sampler.Sampler;
import art.arcane.volmlib.integration.IntegrationMetricType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

class LayMonitorIntegrationServiceTest {
  @AfterEach
  void clearHostMetrics() {
    MetricInstaller.installHostMetrics(null, null);
  }

  @Test
  void shutdownAndCapacityChangesInvalidatePublicationWithoutResettingGeneration() {
    LayMonitorIntegrationService service = new LayMonitorIntegrationService();
    Set<String> key = Set.of("unsupported.metric");
    service.snapshotMetrics(key);
    service.publishSnapshots();
    long generation = service.snapshotMetrics(key).generation();
    LayMonitorConfiguration configuration = new LayMonitorConfiguration();
    configuration.setIntegrationSnapshotMaxMetrics(1);
    try (MockedStatic<LayMonitorConfiguration> settings = Mockito.mockStatic(LayMonitorConfiguration.class)) {
      settings.when(LayMonitorConfiguration::get).thenReturn(configuration);
      service.refreshSnapshots();
      IntegrationMetricSnapshot cleared = service.snapshotMetrics(key);
      Assertions.assertTrue(cleared.samples().isEmpty());
      Assertions.assertTrue(cleared.generation() > generation);
      Assertions.assertThrows(IllegalArgumentException.class,
          () -> service.snapshotMetrics(Set.of("unsupported.metric", "another.metric")));
      service.publishSnapshots();
      generation = service.snapshotMetrics(key).generation();
    }
    try (MockedStatic<Bukkit> bukkit = Mockito.mockStatic(Bukkit.class)) {
      bukkit.when(Bukkit::getServicesManager).thenReturn(Mockito.mock(ServicesManager.class));
      service.unregister();
      IntegrationMetricSnapshot cleared = service.snapshotMetrics(key);
      Assertions.assertTrue(cleared.samples().isEmpty());
      Assertions.assertTrue(cleared.generation() > generation);
    }
  }

  @Test
  void snapshotsReadOnlyPublicationsAndPreserveSamplerCaptureTime() {
    long sampledAt = System.currentTimeMillis() - 5_000L;
    Sampler sampler = Mockito.mock(Sampler.class);
    Mockito.when(sampler.captureReading()).thenReturn(new Sampler.Reading(7D, sampledAt, true, Sampler.Metadata.UNKNOWN, ""));
    LayMonitorIntegrationService service = new LayMonitorIntegrationService();
    Set<String> keys = Set.of("laymonitor.sampler.alpha");
    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      laymonitor.when(() -> LayMonitor.sampler("alpha")).thenReturn(sampler);
      service.publishSnapshots();
      Assertions.assertTrue(service.snapshotMetrics(keys).samples().isEmpty());
      laymonitor.verifyNoInteractions();
      Mockito.verifyNoInteractions(sampler);

      service.publishSnapshots();
      IntegrationMetricSnapshot first = service.snapshotMetrics(keys);
      Assertions.assertEquals(sampledAt, first.samples().get("laymonitor.sampler.alpha").sampledAtMs());
      Assertions.assertEquals(7D, first.samples().get("laymonitor.sampler.alpha").numericValue());
      Assertions.assertEquals(first, service.snapshotMetrics(keys));
      Mockito.verify(sampler, Mockito.times(1)).captureReading();
      Assertions.assertTrue(service.capabilities().contains(IntegrationSnapshotProvider.CAPABILITY));
    }
  }

  @Test
  void failedSnapshotCaptureDoesNotReuseAnAvailableValue() {
    Sampler sampler = Mockito.mock(Sampler.class);
    Mockito.when(sampler.captureReading()).thenReturn(new Sampler.Reading(7D, 0L, false, Sampler.Metadata.UNKNOWN, "warming-up"));
    LayMonitorIntegrationService service = new LayMonitorIntegrationService();
    Set<String> keys = Set.of("laymonitor.sampler.alpha");
    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      laymonitor.when(() -> LayMonitor.sampler("alpha")).thenReturn(sampler);
      service.snapshotMetrics(keys);
      service.publishSnapshots();
      Assertions.assertFalse(service.snapshotMetrics(keys).samples().get("laymonitor.sampler.alpha").available());
    }
  }

  @Test
  void readsDescriptorMetadataFromTheCapturedObservation() {
    Sampler sampler = Mockito.mock(Sampler.class);
    Sampler.Metadata captured = new Sampler.Metadata(500L, 1_750L, Sampler.Quality.ESTIMATED, "ms");
    Mockito.when(sampler.metadata()).thenReturn(new Sampler.Metadata(1_000L, 1_000L, Sampler.Quality.UNKNOWN, ""));
    Mockito.when(sampler.captureReading()).thenReturn(new Sampler.Reading(7D, 123L, true, captured, ""));
    LayMonitorIntegrationService service = new LayMonitorIntegrationService();
    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      laymonitor.when(() -> LayMonitor.sampler("alpha")).thenReturn(sampler);
      IntegrationMetricSample result = service.captureSnapshotMetric("laymonitor.sampler.alpha");
      Assertions.assertEquals("ms", result.descriptor().unit());
      Assertions.assertEquals("ESTIMATED", result.descriptor().tags().get("measurement-quality"));
      Assertions.assertEquals("500", result.descriptor().tags().get("sample-interval-ms"));
      Assertions.assertEquals("1750", result.descriptor().tags().get("sample-window-ms"));
      Mockito.verify(sampler, Mockito.never()).metadata();
    }
  }

  @Test
  void unavailablePublicationRetainsItsSourceTimeAndMetadata() {
    Sampler sampler = Mockito.mock(Sampler.class);
    Sampler.Metadata captured = new Sampler.Metadata(5_000L, 0L, Sampler.Quality.MEASURED, "bytes");
    Mockito.when(sampler.captureReading()).thenReturn(new Sampler.Reading(7D, 123L, false, captured, "stale"));
    LayMonitorIntegrationService service = new LayMonitorIntegrationService();
    Set<String> keys = Set.of("laymonitor.sampler.alpha");
    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      laymonitor.when(() -> LayMonitor.sampler("alpha")).thenReturn(sampler);
      service.snapshotMetrics(keys);
      service.publishSnapshots();
      IntegrationMetricSample result = service.snapshotMetrics(keys).samples().get("laymonitor.sampler.alpha");
      Assertions.assertFalse(result.available());
      Assertions.assertEquals(123L, result.sampledAtMs());
      Assertions.assertEquals("stale", result.message());
      Assertions.assertEquals("bytes", result.descriptor().unit());
      Assertions.assertEquals("5000", result.descriptor().tags().get("sample-interval-ms"));
    }
  }

  @Test
  void exposesDeterministicGlobalSamplerDescriptors() {
    MetricInstaller.installHostMetrics(
        () -> new LinkedHashSet<>(List.of("zeta", "unknown", "alpha")),
        key -> 0D
    );
    LayMonitorIntegrationService service = new LayMonitorIntegrationService();

    List<IntegrationMetricDescriptor> descriptors = new ArrayList<>(service.metricDescriptors());

    Assertions.assertEquals(
        List.of("laymonitor.sampler.alpha", "laymonitor.sampler.zeta"),
        descriptors.stream().map(IntegrationMetricDescriptor::key).toList()
    );
    IntegrationMetricDescriptor alpha = descriptors.getFirst();
    Assertions.assertEquals(IntegrationMetricType.DOUBLE, alpha.type());
    Assertions.assertEquals("", alpha.unit());
    Assertions.assertEquals(
        Map.of(
            "plugin", "laymonitor",
            "domain", "sampler",
            "scope", "global",
            "sampler-id", "alpha",
            "measurement-quality", "UNKNOWN",
            "sample-interval-ms", "0",
            "sample-window-ms", "0"
        ),
        alpha.tags()
    );
  }

  @Test
  void samplesRequestedSamplersWithTheirOriginalSourceTimes() {
    Sampler alpha = Mockito.mock(Sampler.class);
    Sampler beta = Mockito.mock(Sampler.class);
    Mockito.when(alpha.captureReading()).thenReturn(new Sampler.Reading(12.5D, 123L, true, Sampler.Metadata.UNKNOWN, ""));
    Mockito.when(beta.captureReading()).thenReturn(new Sampler.Reading(7D, 456L, true, Sampler.Metadata.UNKNOWN, ""));
    LayMonitorIntegrationService service = new LayMonitorIntegrationService();
    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      laymonitor.when(() -> LayMonitor.sampler("alpha")).thenReturn(alpha);
      laymonitor.when(() -> LayMonitor.sampler("beta")).thenReturn(beta);
      Map<String, IntegrationMetricSample> samples = service.sampleMetrics(Set.of("laymonitor.sampler.beta", "laymonitor.sampler.alpha"));
      Assertions.assertEquals(List.of("laymonitor.sampler.alpha", "laymonitor.sampler.beta"), new ArrayList<>(samples.keySet()));
      Assertions.assertEquals(12.5D, samples.get("laymonitor.sampler.alpha").numericValue());
      Assertions.assertEquals(7D, samples.get("laymonitor.sampler.beta").numericValue());
      Assertions.assertEquals(123L, samples.get("laymonitor.sampler.alpha").sampledAtMs());
      Assertions.assertEquals(456L, samples.get("laymonitor.sampler.beta").sampledAtMs());
      Mockito.verify(alpha).captureReading();
      Mockito.verify(beta).captureReading();
      Mockito.verify(alpha).markDemand();
    }
  }

  @Test
  void returnsUnavailableWithoutSamplingUnknownOrNonFiniteValues() {
    Sampler sampler = Mockito.mock(Sampler.class);
    Mockito.when(sampler.captureReading()).thenReturn(new Sampler.Reading(Double.NaN, 123L, true, Sampler.Metadata.UNKNOWN, ""));
    LayMonitorIntegrationService service = new LayMonitorIntegrationService();
    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      laymonitor.when(() -> LayMonitor.sampler("non-finite")).thenReturn(sampler);
      Map<String, IntegrationMetricSample> samples = service.sampleMetrics(Set.of(
          "laymonitor.sampler.non-finite", "laymonitor.sampler.missing", "iris.pregen-queue"));
      Assertions.assertFalse(samples.get("laymonitor.sampler.non-finite").available());
      Assertions.assertEquals("non-finite", samples.get("laymonitor.sampler.non-finite").message());
      Assertions.assertEquals("laymonitor-sampler-not-registered", samples.get("laymonitor.sampler.missing").message());
      Assertions.assertEquals("laymonitor-does-not-publish-this-metric", samples.get("iris.pregen-queue").message());
      Mockito.verify(sampler).captureReading();
    }
  }

  @Test
  void isolatesSamplerFailuresWithinRequestedBatch() {
    Sampler broken = Mockito.mock(Sampler.class);
    Sampler healthy = Mockito.mock(Sampler.class);
    Mockito.when(broken.captureReading()).thenThrow(new IllegalStateException("broken sampler"));
    Mockito.when(healthy.captureReading()).thenReturn(new Sampler.Reading(4.25D, 123L, true, Sampler.Metadata.UNKNOWN, ""));
    LayMonitorIntegrationService service = new LayMonitorIntegrationService();
    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      laymonitor.when(() -> LayMonitor.sampler("broken")).thenReturn(broken);
      laymonitor.when(() -> LayMonitor.sampler("healthy")).thenReturn(healthy);
      Map<String, IntegrationMetricSample> samples = service.sampleMetrics(Set.of("laymonitor.sampler.broken", "laymonitor.sampler.healthy"));
      laymonitor.verify(() -> LayMonitor.warn(Mockito.contains("id=broken"), Mockito.any(IllegalStateException.class)));
      Assertions.assertFalse(samples.get("laymonitor.sampler.broken").available());
      Assertions.assertEquals("laymonitor-sampler-error:IllegalStateException", samples.get("laymonitor.sampler.broken").message());
      Assertions.assertTrue(samples.get("laymonitor.sampler.healthy").available());
      Assertions.assertEquals(4.25D, samples.get("laymonitor.sampler.healthy").numericValue());
    }
  }

  @Test
  void returnsEmptyBatchForMissingDemand() {
    AtomicInteger hostKeyReads = new AtomicInteger();
    MetricInstaller.installHostMetrics(
        () -> {
          hostKeyReads.incrementAndGet();
          return Set.of("alpha");
        },
        key -> 1D
    );
    LayMonitorIntegrationService service = new LayMonitorIntegrationService();

    Assertions.assertTrue(service.sampleMetrics(null).isEmpty());
    Assertions.assertTrue(service.sampleMetrics(Set.of()).isEmpty());
    Assertions.assertEquals(0, hostKeyReads.get());
  }
}
