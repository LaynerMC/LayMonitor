package art.arcane.laymonitor.api.test.checks;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.feature.Feature;
import art.arcane.laymonitor.api.test.TestCheck;
import art.arcane.laymonitor.api.test.TestReport;
import art.arcane.laymonitor.api.test.TestStatus;
import art.arcane.laymonitor.core.controller.FeatureController;
import art.arcane.laymonitor.util.common.scheduling.J;
import art.arcane.laymonitor.util.project.registry.Registry;
import org.bukkit.Bukkit;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

class FeatureLifecycleCheckFilterTest {
  @Test
  @SuppressWarnings("unchecked")
  void featuresTheControllerRefusesToActivateAreNotCycled() {
    LayMonitor previous = LayMonitor.instance;
    LayMonitor plugin = Mockito.mock(LayMonitor.class);
    FeatureController controller = Mockito.mock(FeatureController.class);
    Registry<Feature> registry = Mockito.mock(Registry.class);
    Feature refused = feature("capability-absent");
    Feature accepted = feature("capability-present");
    Map<String, Feature> active = new HashMap<>();
    active.put(accepted.getId(), accepted);
    AtomicInteger completions = new AtomicInteger();

    Mockito.when(registry.all()).thenReturn(List.of(refused, accepted));
    Mockito.when(controller.getFeatures()).thenReturn(registry);
    Mockito.when(controller.getActiveFeatures()).thenReturn(active);
    Mockito.when(controller.shouldActivateFeature(refused)).thenReturn(false);
    Mockito.when(controller.shouldActivateFeature(accepted)).thenReturn(true);
    Mockito.doAnswer(invocation -> {
      Feature feature = invocation.getArgument(0);
      active.remove(feature.getId());
      return null;
    }).when(controller).deactivateFeature(Mockito.any(Feature.class));
    Mockito.doAnswer(invocation -> {
      Feature feature = invocation.getArgument(0);
      if (controller.shouldActivateFeature(feature)) {
        active.put(feature.getId(), feature);
      }
      return null;
    }).when(controller).activateFeature(Mockito.any(Feature.class));
    LayMonitor.instance = plugin;

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class);
         MockedStatic<J> scheduling = Mockito.mockStatic(J.class);
         MockedStatic<Bukkit> bukkit = Mockito.mockStatic(Bukkit.class)) {
      laymonitor.when(() -> LayMonitor.controller(FeatureController.class)).thenReturn(controller);
      scheduling.when(() -> J.s(Mockito.any(Runnable.class), Mockito.anyInt())).thenAnswer(invocation -> {
        Runnable task = invocation.getArgument(0);
        task.run();
        return null;
      });
      bukkit.when(Bukkit::getWorlds).thenReturn(List.of());
      TestReport report = new TestReport("Paper", "26.1", false, true, 0L);

      new FeatureLifecycleCheck().run(report, completions::incrementAndGet);

      Assertions.assertEquals(1, completions.get());
      Assertions.assertEquals(0, report.count(TestStatus.FAIL));
      Assertions.assertTrue(report.checks().stream().noneMatch(check -> refused.getId().equals(check.name())));
      Assertions.assertEquals(TestStatus.PASS, find(report, accepted.getId()).status());
      Mockito.verify(controller, Mockito.never()).deactivateFeature(refused);
      Mockito.verify(controller, Mockito.never()).activateFeature(refused);
      Assertions.assertTrue(active.containsKey(accepted.getId()));
    } finally {
      LayMonitor.instance = previous;
    }
  }

  private static Feature feature(String id) {
    Feature feature = Mockito.mock(Feature.class);
    Mockito.when(feature.getId()).thenReturn(id);
    Mockito.when(feature.isEnabled()).thenReturn(true);
    return feature;
  }

  private static TestCheck find(TestReport report, String name) {
    for (TestCheck check : report.checks()) {
      if (name.equals(check.name())) {
        return check;
      }
    }
    throw new AssertionError("Missing test result for " + name);
  }
}
