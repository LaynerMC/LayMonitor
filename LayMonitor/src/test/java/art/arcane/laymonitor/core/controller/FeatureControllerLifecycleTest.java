package art.arcane.laymonitor.core.controller;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.feature.CapabilityGatedFeature;
import art.arcane.laymonitor.api.feature.Feature;
import art.arcane.laymonitor.api.feature.FeatureIntegrityListener;
import art.arcane.laymonitor.api.feature.LayMonitorTickedFeature;
import art.arcane.laymonitor.api.feature.LayMonitorCapabilityFeature;
import art.arcane.laymonitor.core.integration.IntegrationCapabilitySupport;
import art.arcane.laymonitor.model.LayMonitorConfiguration;
import art.arcane.laymonitor.util.common.scheduling.J;
import art.arcane.laymonitor.util.common.scheduling.Ticker;
import art.arcane.laymonitor.util.project.registry.Registry;
import art.arcane.laymonitor.platform.Subscription;
import org.bukkit.event.Listener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

class FeatureControllerLifecycleTest {
  private LayMonitor previous;
  private LayMonitor plugin;
  private Ticker ticker;
  private FeatureController controller;

  @BeforeEach
  void setUp() {
    previous = LayMonitor.instance;
    plugin = Mockito.mock(LayMonitor.class);
    ticker = Mockito.mock(Ticker.class);
    LayMonitor.instance = plugin;
    Mockito.when(plugin.getTicker()).thenReturn(ticker);
    Mockito.when(plugin.isEnabled()).thenReturn(true);
    Mockito.when(plugin.isMonitoringOnly()).thenReturn(false);

    controller = new FeatureController();
    controller.setActiveFeatures(new ConcurrentHashMap<>());
    controller.setTickedFeatures(new HashMap<>());
  }

  @AfterEach
  void tearDown() {
    LayMonitor.instance = previous;
  }

  @Test
  void activateFeatureEnforcesEveryCanonicalGate() {
    Feature disabled = feature("disabled", false, -1);
    Feature runtimeBlocked = feature("runtime-blocked", true, -1);
    Feature secretBlocked = gatedFeature("secret-blocked", true, Set.of());
    CapabilityGatedFeature secretGate = (CapabilityGatedFeature) secretBlocked;
    Mockito.when(secretGate.isSecretBundle()).thenReturn(true);
    Feature capabilityBlocked = gatedFeature("capability-blocked", false, Set.of("adapt"));
    LayMonitorConfiguration configuration = Mockito.mock(LayMonitorConfiguration.class);
    Mockito.when(configuration.isIntegrationSecretsEnabled()).thenReturn(false);

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class);
         MockedStatic<LayMonitorConfiguration> configurations = Mockito.mockStatic(LayMonitorConfiguration.class);
         MockedStatic<IntegrationCapabilitySupport> capabilities = Mockito.mockStatic(IntegrationCapabilitySupport.class)) {
      configurations.when(LayMonitorConfiguration::get).thenReturn(configuration);
      capabilities.when(() -> IntegrationCapabilitySupport.hasCapability(null, "adapt")).thenReturn(false);

      controller.activateFeature(disabled);
      Mockito.when(plugin.isMonitoringOnly()).thenReturn(true);
      controller.activateFeature(runtimeBlocked);
      Mockito.when(plugin.isMonitoringOnly()).thenReturn(false);
      controller.activateFeature(secretBlocked);
      controller.activateFeature(capabilityBlocked);

      Assertions.assertTrue(controller.getActiveFeatures().isEmpty());
      Mockito.verify(disabled, Mockito.never()).onActivate();
      Mockito.verify(runtimeBlocked, Mockito.never()).onActivate();
      Mockito.verify(secretBlocked, Mockito.never()).onActivate();
      Mockito.verify(capabilityBlocked, Mockito.never()).onActivate();
    }
  }

  @Test
  void secretFeaturesRemainRegisteredAndFollowTheLiveConfigurationGate() {
    LayMonitorCapabilityFeature feature = Mockito.mock(LayMonitorCapabilityFeature.class);
    stubFeature(feature, "secret-live", true, -1);
    Mockito.when(feature.isSecretBundle()).thenReturn(true);
    Mockito.when(feature.requiredCapabilities()).thenReturn(Set.of("iris"));
    Mockito.when(feature.autoRegister()).thenCallRealMethod();
    Mockito.when(plugin.isReady()).thenReturn(true);
    LayMonitorConfiguration configuration = new LayMonitorConfiguration();
    controller.setFeatures(registry(Map.of(feature.getId(), feature)));

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class);
         MockedStatic<LayMonitorConfiguration> configurations = Mockito.mockStatic(LayMonitorConfiguration.class);
         MockedStatic<IntegrationCapabilitySupport> capabilities = Mockito.mockStatic(IntegrationCapabilitySupport.class)) {
      configurations.when(LayMonitorConfiguration::get).thenReturn(configuration);
      capabilities.when(() -> IntegrationCapabilitySupport.isPluginInstalled("iris")).thenReturn(true);
      capabilities.when(() -> IntegrationCapabilitySupport.hasCapability(null, "iris")).thenReturn(true);

      Assertions.assertTrue(feature.autoRegister());
      controller.reconcileRuntimeMode();
      Assertions.assertTrue(controller.getActiveFeatures().isEmpty());

      configuration.setIntegrationSecretsEnabled(true);
      controller.reconcileRuntimeMode();
      Assertions.assertEquals(Set.of("secret-live"), controller.getActiveFeatures().keySet());
      Mockito.verify(feature).onActivate();

      configuration.setIntegrationSecretsEnabled(false);
      controller.reconcileRuntimeMode();
      Assertions.assertTrue(controller.getActiveFeatures().isEmpty());
      Mockito.verify(feature).onDeactivate();

      capabilities.when(() -> IntegrationCapabilitySupport.isPluginInstalled("iris")).thenReturn(false);
      Assertions.assertFalse(feature.autoRegister());
    }
  }

  @Test
  void pausedReconcileLeavesFeatureGatesUntouchedUntilResumed() {
    Feature feature = feature("paused-reconcile", true, -1);
    Mockito.when(plugin.isReady()).thenReturn(true);
    controller.setFeatures(registry(Map.of(feature.getId(), feature)));
    controller.setReconcilePaused(true);

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      controller.reconcileRuntimeMode();

      Assertions.assertTrue(controller.getActiveFeatures().isEmpty());
      Mockito.verify(feature, Mockito.never()).onActivate();

      controller.setReconcilePaused(false);
      controller.reconcileRuntimeMode();

      Assertions.assertEquals(Set.of("paused-reconcile"), controller.getActiveFeatures().keySet());
    }
  }

  @Test
  void activationRollsBackEveryStartedResourceWhenCommitFails() {
    Feature feature = listenerFeature("transactional", true, 50);
    Listener listener = (Listener) feature;
    RuntimeException failure = new IllegalStateException("commit failed");
    Map<String, Feature> active = new FailingFeatureMap(failure);
    controller.setActiveFeatures(active);

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      Assertions.assertDoesNotThrow(() -> controller.activateFeature(feature));

      Assertions.assertTrue(active.isEmpty());
      Assertions.assertTrue(controller.getTickedFeatures().isEmpty());
      Mockito.verify(plugin).registerListener(listener);
      Mockito.verify(plugin).unregisterListener(listener);
      Mockito.verify(ticker).unregister(Mockito.any(LayMonitorTickedFeature.class));
      Mockito.verify(feature).onDeactivate();
      laymonitor.verify(() -> LayMonitor.reportError("Failed to activate feature transactional.", failure));
    }
  }

  @Test
  void postStartContinuesAfterFeatureActivationFailure() {
    Feature broken = feature("broken", true, -1);
    Feature healthy = feature("healthy", true, -1);
    RuntimeException failure = new IllegalStateException("activation failed");
    Mockito.doThrow(failure).when(broken).onActivate();
    controller.setFeatures(registry(Map.of("broken", broken, "healthy", healthy)));

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      Assertions.assertDoesNotThrow(controller::postStart);

      Assertions.assertEquals(Set.of("healthy"), controller.getActiveFeatures().keySet());
      Mockito.verify(broken).onDeactivate();
      Mockito.verify(healthy).onActivate();
      laymonitor.verify(() -> LayMonitor.reportError("Failed to activate feature broken.", failure));
    }
  }

  @Test
  void stopRunsEveryCleanupStepAndContinuesAfterFailures() {
    Feature broken = listenerFeature("broken", true, -1);
    Feature healthy = feature("healthy", true, -1);
    Listener listener = (Listener) broken;
    Subscription scheduled = Mockito.mock(Subscription.class);
    RuntimeException schedulerFailure = new IllegalStateException("scheduler cleanup failed");
    RuntimeException lifecycleFailure = new IllegalStateException("deactivation failed");
    Mockito.doThrow(schedulerFailure).when(scheduled).cancel();
    Mockito.doThrow(lifecycleFailure).when(broken).onDeactivate();
    Map<String, Feature> active = new LinkedHashMap<>();
    active.put(broken.getId(), broken);
    active.put(healthy.getId(), healthy);
    controller.setActiveFeatures(active);
    controller.getTickedFeatures().put(broken.getId(), scheduled);
    controller.setFeatures(registry(Map.of()));

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      IllegalStateException stopFailure = Assertions.assertThrows(
          IllegalStateException.class,
          controller::stop
      );

      Assertions.assertEquals("One or more features failed to stop cleanly", stopFailure.getMessage());
      Assertions.assertTrue(controller.getActiveFeatures().isEmpty());
      Assertions.assertTrue(controller.getTickedFeatures().isEmpty());
      Mockito.verify(plugin).unregisterListener(listener);
      Mockito.verify(broken).onDeactivate();
      Mockito.verify(healthy).onDeactivate();
      laymonitor.verify(() -> LayMonitor.reportError("Failed to deactivate feature broken.", schedulerFailure));
      Assertions.assertEquals(List.of(lifecycleFailure), List.of(schedulerFailure.getSuppressed()));
    }
  }

  @Test
  void queuedGateReconcileCannotLayMonitorivateAFeatureAfterStop() {
    Feature feature = feature("queued", true, -1);
    AtomicReference<Runnable> queued = new AtomicReference<>();
    controller.setFeatures(registry(Map.of(feature.getId(), feature)));
    Mockito.when(plugin.isReady()).thenReturn(true);

    try (MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      scheduling.when(() -> J.s(Mockito.any(Runnable.class))).thenAnswer(invocation -> {
        queued.set(invocation.getArgument(0));
        return null;
      });

      controller.onTick();
      Assertions.assertNotNull(queued.get());
      controller.stop();
      queued.get().run();

      Assertions.assertTrue(controller.getActiveFeatures().isEmpty());
      Mockito.verify(feature, Mockito.never()).onActivate();
    }
  }

  @Test
  void disabledIntegrityFeatureKeepsReceivingTicksWithoutActivation() {
    Feature feature = integrityFeature("mob-stacking", false);
    FeatureIntegrityListener listener = (FeatureIntegrityListener) feature;
    controller.setFeatures(registry(Map.of(feature.getId(), feature)));
    Mockito.when(plugin.isReady()).thenReturn(true);

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class);
         MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      controller.postStart();
      controller.onTick();
      controller.onTick();

      Mockito.verify(plugin).registerListener(listener);
      Mockito.verify(listener, Mockito.times(2)).onIntegrityTick();
      Mockito.verify(feature, Mockito.never()).onActivate();
      Assertions.assertTrue(controller.getActiveFeatures().isEmpty());
      Assertions.assertTrue(controller.getTickedFeatures().isEmpty());
    }
  }

  @Test
  void integrityTicksWaitForReadinessAndPauseDuringReloadAndStop() {
    Feature feature = integrityFeature("mob-stacking", false);
    FeatureIntegrityListener listener = (FeatureIntegrityListener) feature;
    controller.setFeatures(registry(Map.of(feature.getId(), feature)));

    try (MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      controller.onTick();
      Mockito.verify(listener, Mockito.never()).onIntegrityTick();
      Mockito.when(plugin.isReady()).thenReturn(true);
      controller.setReconcilePaused(true);
      controller.onTick();
      Mockito.verify(listener, Mockito.never()).onIntegrityTick();
      controller.setReconcilePaused(false);
      controller.onTick();
      controller.stop();
      controller.onTick();

      Mockito.verify(listener).onIntegrityTick();
      Mockito.verify(plugin).unregisterListener(listener);
    }
  }

  @Test
  void integrityFailureDoesNotPreventOtherFeaturesFromRecovering() {
    Feature broken = integrityFeature("broken", false);
    Feature healthy = integrityFeature("healthy", false);
    RuntimeException failure = new IllegalStateException("recovery failed");
    Mockito.doThrow(failure).when((FeatureIntegrityListener) broken).onIntegrityTick();
    Map<String, Feature> features = new LinkedHashMap<>();
    features.put(broken.getId(), broken);
    features.put(healthy.getId(), healthy);
    controller.setFeatures(registry(features));
    Mockito.when(plugin.isReady()).thenReturn(true);

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class);
         MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      Assertions.assertDoesNotThrow(controller::onTick);

      Mockito.verify((FeatureIntegrityListener) healthy).onIntegrityTick();
      laymonitor.verify(() -> LayMonitor.reportError("Failed to reconcile integrity feature broken.", failure));
    }
  }

  private Feature integrityFeature(String id, boolean enabled) {
    Feature feature = Mockito.mock(Feature.class,
        Mockito.withSettings().extraInterfaces(FeatureIntegrityListener.class));
    stubFeature(feature, id, enabled, -1);
    return feature;
  }

  private Feature feature(String id, boolean enabled, int tickInterval) {
    Feature feature = Mockito.mock(Feature.class);
    stubFeature(feature, id, enabled, tickInterval);
    return feature;
  }

  private Feature listenerFeature(String id, boolean enabled, int tickInterval) {
    Feature feature = Mockito.mock(
        Feature.class,
        Mockito.withSettings().extraInterfaces(Listener.class)
    );
    stubFeature(feature, id, enabled, tickInterval);
    return feature;
  }

  private Feature gatedFeature(String id, boolean secret, Set<String> capabilities) {
    Feature feature = Mockito.mock(
        Feature.class,
        Mockito.withSettings().extraInterfaces(CapabilityGatedFeature.class)
    );
    stubFeature(feature, id, true, -1);
    CapabilityGatedFeature gated = (CapabilityGatedFeature) feature;
    Mockito.when(gated.isSecretBundle()).thenReturn(secret);
    Mockito.when(gated.requiredCapabilities()).thenReturn(capabilities);
    return feature;
  }

  private void stubFeature(Feature feature, String id, boolean enabled, int tickInterval) {
    Mockito.when(feature.getId()).thenReturn(id);
    Mockito.when(feature.isEnabled()).thenReturn(enabled);
    Mockito.when(feature.getTickInterval()).thenReturn(tickInterval);
  }

  @SuppressWarnings("unchecked")
  private Registry<Feature> registry(Map<String, Feature> features) {
    Registry<Feature> registry = Mockito.mock(Registry.class);
    Set<String> ids = new LinkedHashSet<>(features.keySet());
    Mockito.when(registry.ids()).thenReturn(ids);
    Mockito.when(registry.size()).thenReturn(features.size());
    Mockito.when(registry.all()).thenReturn(features.values());
    for (Map.Entry<String, Feature> entry : features.entrySet()) {
      Mockito.when(registry.get(entry.getKey())).thenReturn(entry.getValue());
    }
    return registry;
  }

  private static final class FailingFeatureMap extends HashMap<String, Feature> {
    private final RuntimeException failure;

    private FailingFeatureMap(RuntimeException failure) {
      this.failure = failure;
    }

    @Override
    public Feature put(String key, Feature value) {
      throw failure;
    }
  }
}
