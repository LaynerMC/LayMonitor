package art.arcane.laymonitor.api.metric;

import art.arcane.laymonitor.api.metric.internal.MetricInstaller;
import art.arcane.laymonitor.api.metric.internal.PublishedMetricStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

class LayMonitorMetricsTest {
  private static final String SOURCE = "guardianpets";
  private static final String LIVE = "guardianpets.pets.live";

  @AfterEach
  void uninstallEverything() {
    MetricInstaller.install(null);
    MetricInstaller.installHostMetrics(null, null);
  }

  @Test
  void everyCallIsSafeAndInertWhenLayMonitorIsAbsent() {
    MetricInstaller.install(null);

    Assertions.assertFalse(LayMonitorMetrics.available());
    Assertions.assertFalse(LayMonitorMetrics.accepting(SOURCE));
    Assertions.assertFalse(LayMonitorMetrics.publish(SOURCE, LIVE, 1D));
    Assertions.assertFalse(LayMonitorMetrics.publish(SOURCE, LIVE, 1D, System.currentTimeMillis()));
    LayMonitorMetrics.withdraw(SOURCE, LIVE);
    Assertions.assertTrue(LayMonitorMetrics.publishedSourceIds().isEmpty());
  }

  @Test
  void publishingReachesTheBoundStore() {
    PublishedMetricStore store = new PublishedMetricStore();
    store.declare(SOURCE, List.of(LayMonitorModMetric.gauge(LIVE, "Live Pets", " pets")));
    MetricInstaller.install(store);

    Assertions.assertTrue(LayMonitorMetrics.available());
    Assertions.assertTrue(LayMonitorMetrics.accepting(SOURCE));
    Assertions.assertTrue(LayMonitorMetrics.publish(SOURCE, LIVE, 42D));
    Assertions.assertEquals(42D, store.valueOr(LIVE, -1D, System.currentTimeMillis()));
    Assertions.assertEquals(Set.of(SOURCE), LayMonitorMetrics.publishedSourceIds());
  }

  @Test
  void publishingAnUndeclaredSourceIsRefused() {
    MetricInstaller.install(new PublishedMetricStore());
    Assertions.assertFalse(LayMonitorMetrics.accepting(SOURCE));
    Assertions.assertFalse(LayMonitorMetrics.publish(SOURCE, LIVE, 1D));
  }

  @Test
  void withdrawClearsTheReading() {
    PublishedMetricStore store = new PublishedMetricStore();
    store.declare(SOURCE, List.of(LayMonitorModMetric.gauge(LIVE, "Live Pets", " pets")));
    MetricInstaller.install(store);

    LayMonitorMetrics.publish(SOURCE, LIVE, 42D);
    LayMonitorMetrics.withdraw(SOURCE, LIVE);

    Assertions.assertFalse(store.available(LIVE, System.currentTimeMillis()));
  }

  @Test
  void uninstallOnlyClearsTheMatchingStore() {
    PublishedMetricStore first = new PublishedMetricStore();
    PublishedMetricStore second = new PublishedMetricStore();

    MetricInstaller.install(first);
    MetricInstaller.uninstall(second);
    Assertions.assertSame(first, MetricInstaller.binding());

    MetricInstaller.uninstall(first);
    Assertions.assertNull(MetricInstaller.binding());
  }

  @Test
  void hostMetricsAreUnreadableUntilLayMonitorBindsThem() {
    MetricInstaller.installHostMetrics(null, null);

    Assertions.assertTrue(LayMonitorMetrics.hostMetricKeys().isEmpty());
    Assertions.assertTrue(Double.isNaN(LayMonitorMetrics.readHostMetric("tick-time")));
    Assertions.assertFalse(LayMonitorMetrics.hostMetricAvailable("tick-time"));
  }

  @Test
  void laymonitorPublishesItsOwnNumbersThroughTheSameFacade() {
    Map<String, Double> host = Map.of("tick-time", 21.5D, "entities", 1200D);
    MetricInstaller.installHostMetrics(host::keySet, key -> host.getOrDefault(key, Double.NaN));

    Assertions.assertEquals(Set.of("tick-time", "entities"), LayMonitorMetrics.hostMetricKeys());
    Assertions.assertEquals(21.5D, LayMonitorMetrics.readHostMetric("tick-time"));
    Assertions.assertTrue(LayMonitorMetrics.hostMetricAvailable("entities"));
    Assertions.assertFalse(LayMonitorMetrics.hostMetricAvailable("not-a-sampler"));
    Assertions.assertTrue(Double.isNaN(LayMonitorMetrics.readHostMetric("not-a-sampler")));
  }

  @Test
  void hostMetricReadsRejectBlankKeysWithoutCallingTheReader() {
    boolean[] called = {false};
    MetricInstaller.installHostMetrics(Set::of, key -> {
      called[0] = true;
      return 1D;
    });

    Assertions.assertTrue(Double.isNaN(LayMonitorMetrics.readHostMetric("  ")));
    Assertions.assertTrue(Double.isNaN(LayMonitorMetrics.readHostMetric(null)));
    Assertions.assertFalse(called[0]);
  }

  @Test
  void aNullHostKeySupplierResultIsTreatedAsEmpty() {
    MetricInstaller.installHostMetrics(() -> null, key -> Double.NaN);
    Assertions.assertTrue(LayMonitorMetrics.hostMetricKeys().isEmpty());
  }
}
