package art.arcane.laymonitor.content.feature;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.feature.CapabilityGatedFeature;
import art.arcane.laymonitor.api.feature.Feature;
import art.arcane.laymonitor.api.metric.LayMonitorModMetric;
import art.arcane.laymonitor.api.metric.internal.MetricInstaller;
import art.arcane.laymonitor.api.metric.internal.PublishedMetricStore;
import art.arcane.laymonitor.core.controller.FeatureController;
import art.arcane.laymonitor.core.integration.IntegrationCapabilitySupport;
import art.arcane.laymonitor.util.common.scheduling.Ticker;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.List;
import java.util.Map;
import java.util.Set;

class FeatureAnimusMapsTest {
  private LayMonitor previous;

  @BeforeEach
  void setUp() {
    previous = LayMonitor.instance;
    LayMonitor plugin = Mockito.mock(LayMonitor.class);
    Mockito.when(plugin.isEnabled()).thenReturn(true);
    Mockito.when(plugin.isMonitoringOnly()).thenReturn(false);
    Mockito.when(plugin.getTicker()).thenReturn(Mockito.mock(Ticker.class));
    LayMonitor.instance = plugin;
  }

  @AfterEach
  void tearDown() {
    LayMonitor.instance = previous;
    MetricInstaller.install(null);
  }

  @Test
  void everyAnimusMapIsGatedOnTheAnimusSourceAndUsesTheIntegrationPrefix() {
    for (Feature feature : features()) {
      Assertions.assertTrue(feature.getId().startsWith("animus-"), feature.getId());
      Assertions.assertEquals("animus", IntegrationCapabilitySupport.integrationPluginFor(feature.getId()));
      Assertions.assertEquals(Set.of("animus"), ((CapabilityGatedFeature) feature).requiredCapabilities());
    }
  }

  @Test
  void mapsActivateOnlyWhileAnimusDeclaresItsMetricSource() {
    FeatureController controller = new FeatureController();
    PublishedMetricStore store = new PublishedMetricStore();
    MetricInstaller.install(store);

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      for (Feature feature : features()) {
        Assertions.assertFalse(controller.shouldActivateFeature(feature), feature.getId());
      }
      Assertions.assertFalse(IntegrationCapabilitySupport.isCapabilityPresent(null, "animus"));

      store.declare("animus", List.of(LayMonitorModMetric.millis("animus.cost.navigation_ms", "Navigation")));
      for (Feature feature : features()) {
        Assertions.assertTrue(controller.shouldActivateFeature(feature), feature.getId());
      }
      Assertions.assertTrue(IntegrationCapabilitySupport.isCapabilityPresent(null, "animus"));

      store.withdrawSource("animus");
      for (Feature feature : features()) {
        Assertions.assertFalse(controller.shouldActivateFeature(feature), feature.getId());
      }
      Assertions.assertFalse(IntegrationCapabilitySupport.isCapabilityPresent(null, "animus"));
    }
  }

  @Test
  void overlayAddsPressureOnlyFromAnimusPressureAndMeasuredCost() {
    double baseOnly = AnimusPressureHeatmap.pressureScore(100D, Double.NaN, Double.NaN);
    Assertions.assertEquals(35D, baseOnly, 1.0E-9D);
    Assertions.assertEquals(baseOnly, AnimusPressureHeatmap.pressureScore(100D, 0D, 0D), 1.0E-9D);
    Assertions.assertTrue(AnimusPressureHeatmap.pressureScore(100D, 60D, 0D) > baseOnly);
    Assertions.assertTrue(AnimusPressureHeatmap.pressureScore(100D, 0D, 25D) > baseOnly);
    Assertions.assertEquals(
        AnimusPressureHeatmap.pressureScore(0D, 100D, 0D),
        AnimusPressureHeatmap.pressureScore(0D, 400D, 0D),
        1.0E-9D
    );
  }

  @Test
  void costPieBucketsSubsystemsInMicrosecondsAndFormatsMilliseconds() {
    AnimusMetrics.Snapshot snapshot = new AnimusMetrics.Snapshot(
        true,
        List.of(
            new AnimusMetrics.Entry("navigation", "Navigation", 4.25D),
            new AnimusMetrics.Entry("gui", "Gui", 0.0001D)
        ),
        List.of(),
        Double.NaN,
        Double.NaN,
        Double.NaN,
        Double.NaN
    );

    Map<String, Long> buckets = AnimusCostSharePieRenderer.costBuckets(snapshot);

    Assertions.assertEquals(Map.of("Navigation", 4250L), buckets);
    Assertions.assertTrue(AnimusCostSharePieRenderer.costBuckets(AnimusMetrics.Snapshot.empty()).isEmpty());
    Assertions.assertEquals("4.25", AnimusCostSharePieRenderer.formatMillis(4250L));
    Assertions.assertEquals("42.5", AnimusCostSharePieRenderer.formatMillis(42_500L));
    Assertions.assertEquals("425", AnimusCostSharePieRenderer.formatMillis(425_000L));
  }

  private static List<Feature> features() {
    return List.of(
        new FeatureAnimusCostSharePieMap(),
        new FeatureAnimusNetworkListMap(),
        new FeatureAnimusRuntimePressureOverlay()
    );
  }
}
