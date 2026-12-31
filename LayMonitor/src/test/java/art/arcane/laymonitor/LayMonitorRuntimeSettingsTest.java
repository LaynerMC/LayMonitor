package art.arcane.laymonitor;

import art.arcane.laymonitor.core.bridge.BytecodeAgent;
import art.arcane.laymonitor.model.LayMonitorConfiguration;
import art.arcane.laymonitor.util.common.scheduling.LayMonitorExecutors;
import art.arcane.volmlib.util.update.BukkitUpdateService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class LayMonitorRuntimeSettingsTest {
  private final List<Runnable> pending = new ArrayList<>();
  private LayMonitorExecutors previousExecutors;
  private LayMonitorConfiguration previousConfiguration;
  private LayMonitorConfiguration configuration;
  private LayMonitor plugin;
  private LayMonitorLifecycle lifecycle;
  private LayMonitorMetrics firstMetrics;
  private LayMonitorMetrics secondMetrics;
  private MockedStatic<LayMonitorMetrics> metrics;
  private MockedStatic<BytecodeAgent> bytecode;
  private MockedStatic<LayMonitor> logging;

  @BeforeEach
  void prepareRuntime() throws Exception {
    previousExecutors = LayMonitor.executors;
    previousConfiguration = (LayMonitorConfiguration) field(LayMonitorConfiguration.class, "configuration").get(null);
    configuration = new LayMonitorConfiguration();
    configuration.setMetrics(false);
    LayMonitorConfiguration.applyHotloadSnapshot(configuration);
    plugin = mock(LayMonitor.class);
    lifecycle = new LayMonitorLifecycle(plugin);
    field(LayMonitorLifecycle.class, "ready").set(lifecycle, true);
    LayMonitor.executors = capturingRuntime();
    firstMetrics = mock(LayMonitorMetrics.class);
    secondMetrics = mock(LayMonitorMetrics.class);
    metrics = mockStatic(LayMonitorMetrics.class);
    metrics.when(() -> LayMonitorMetrics.start(plugin, 24219)).thenReturn(firstMetrics, secondMetrics);
    bytecode = mockStatic(BytecodeAgent.class);
    logging = mockStatic(LayMonitor.class);
  }

  @AfterEach
  void restoreRuntime() throws Exception {
    logging.close();
    bytecode.close();
    metrics.close();
    LayMonitor.executors = previousExecutors;
    field(LayMonitorConfiguration.class, "configuration").set(null, previousConfiguration);
  }

  @Test
  void updateChecksFollowPublishedSettingsAndIgnoreUncommittedEdits() throws Exception {
    BukkitUpdateService updates = mock(BukkitUpdateService.class);
    field(LayMonitorLifecycle.class, "updates").set(lifecycle, updates);
    configuration.setUpdateNotifications(false);
    lifecycle.refreshRuntimeSettings(configuration);
    configuration.setUpdateNotifications(true);
    pending.removeFirst().run();
    assertEquals(false, field(LayMonitorLifecycle.class, "updateNotificationsEnabled").get(lifecycle));
    verify(updates, times(1)).reconfigure();

    apply();
    assertEquals(true, field(LayMonitorLifecycle.class, "updateNotificationsEnabled").get(lifecycle));
    verify(updates, times(2)).reconfigure();

    field(LayMonitorLifecycle.class, "ready").set(lifecycle, false);
    configuration.setUpdateNotifications(false);
    lifecycle.refreshRuntimeSettings(configuration);
    assertEquals(0, pending.size());
    verify(updates, times(2)).reconfigure();
  }

  @Test
  void startsStopsAndRestartsMetricsWithoutDuplicatingTheRuntime() {
    apply();
    metrics.verifyNoInteractions();

    configuration.setMetrics(true);
    apply();
    apply();
    metrics.verify(() -> LayMonitorMetrics.start(plugin, 24219), times(1));

    configuration.setMetrics(false);
    apply();
    apply();
    verify(firstMetrics, times(1)).shutdown();

    configuration.setMetrics(true);
    apply();
    metrics.verify(() -> LayMonitorMetrics.start(plugin, 24219), times(2));
  }

  @Test
  void queuedRefreshUsesTheLatestSettingsWithoutStartingAnObsoleteRuntime() {
    configuration.setMetrics(true);
    lifecycle.refreshRuntimeSettings(configuration);
    configuration.setMetrics(false);
    lifecycle.refreshRuntimeSettings(configuration);
    pending.removeFirst().run();
    pending.removeFirst().run();
    metrics.verifyNoInteractions();
  }

  @Test
  void queuedRefreshDoesNotReadUncommittedConfigEdits() {
    lifecycle.refreshRuntimeSettings(configuration);
    configuration.setMetrics(true);
    configuration.setUnsafeBytecode(true);
    pending.removeFirst().run();
    metrics.verifyNoInteractions();
    bytecode.verifyNoInteractions();
  }

  @Test
  void submittingSettingsDoesNotWaitForAnInFlightRuntimeOperation() throws Exception {
    Object lock = field(LayMonitorLifecycle.class, "runtimeSettingsLock").get(lifecycle);
    CountDownLatch entered = new CountDownLatch(1);
    CountDownLatch release = new CountDownLatch(1);
    CompletableFuture<Void> applying = CompletableFuture.runAsync(() -> {
      synchronized (lock) {
        entered.countDown();
        try {
          assertTrue(release.await(5, TimeUnit.SECONDS));
        } catch (InterruptedException failure) {
          Thread.currentThread().interrupt();
          throw new AssertionError(failure);
        }
      }
    });
    try {
      assertTrue(entered.await(5, TimeUnit.SECONDS));
      assertTimeoutPreemptively(Duration.ofSeconds(1), () -> lifecycle.refreshRuntimeSettings(configuration));
      assertEquals(1, pending.size());
    } finally {
      release.countDown();
      applying.get(5, TimeUnit.SECONDS);
    }
  }

  @Test
  void queuedRefreshCannotStartMetricsAfterShutdown() throws Exception {
    configuration.setMetrics(true);
    lifecycle.refreshRuntimeSettings(configuration);
    field(LayMonitorLifecycle.class, "ready").set(lifecycle, false);
    pending.removeFirst().run();
    lifecycle.refreshRuntimeSettings(configuration);
    assertEquals(0, pending.size());
    metrics.verifyNoInteractions();
  }

  @Test
  void queuedRefreshCannotApplyToAReplacementRuntime() {
    configuration.setMetrics(true);
    lifecycle.refreshRuntimeSettings(configuration);
    LayMonitor.executors = capturingRuntime();
    pending.removeFirst().run();
    metrics.verifyNoInteractions();
  }

  @Test
  void enablingBytecodeAttachesOnceAndDisablingDoesNotPretendToDetachIt() {
    AtomicBoolean installed = new AtomicBoolean();
    bytecode.when(BytecodeAgent::isInstalled).thenAnswer(invocation -> installed.get());
    bytecode.when(BytecodeAgent::install).thenAnswer(invocation -> {
      installed.set(true);
      return null;
    });
    apply();
    bytecode.verifyNoInteractions();
    configuration.setUnsafeBytecode(true);
    apply();
    apply();
    configuration.setUnsafeBytecode(false);
    apply();
    bytecode.verify(BytecodeAgent::install, times(1));
  }

  private void apply() {
    lifecycle.refreshRuntimeSettings(configuration);
    pending.removeFirst().run();
  }

  private static Field field(Class<?> type, String name) throws Exception {
    Field field = type.getDeclaredField(name);
    field.setAccessible(true);
    return field;
  }

  private LayMonitorExecutors capturingRuntime() {
    ExecutorService capturing = new CapturingExecutorService(pending);
    return new LayMonitorExecutors(capturing, capturing);
  }

  private static final class CapturingExecutorService extends AbstractExecutorService {
    private final List<Runnable> pending;

    private CapturingExecutorService(List<Runnable> pending) {
      this.pending = pending;
    }

    @Override
    public void execute(Runnable command) {
      pending.add(command);
    }

    @Override
    public void shutdown() {
    }

    @Override
    public List<Runnable> shutdownNow() {
      return List.of();
    }

    @Override
    public boolean isShutdown() {
      return false;
    }

    @Override
    public boolean isTerminated() {
      return false;
    }

    @Override
    public boolean awaitTermination(long timeout, TimeUnit unit) {
      return true;
    }
  }
}
