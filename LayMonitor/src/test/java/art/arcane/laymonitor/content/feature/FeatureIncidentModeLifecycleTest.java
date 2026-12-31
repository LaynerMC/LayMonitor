package art.arcane.laymonitor.content.feature;

import art.arcane.laymonitor.api.sampler.SamplerHosts;
import art.arcane.laymonitor.util.common.scheduling.J;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;

class FeatureIncidentModeLifecycleTest {
  @Test
  void staleEvaluationCannotCrossADeactivateLayMonitorivateBoundary() {
    FeatureIncidentMode feature = new FeatureIncidentMode();
    List<Runnable> queued = new ArrayList<>();

    try (MockedStatic<SamplerHosts> samplers = Mockito.mockStatic(SamplerHosts.class);
         MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      scheduling.when(() -> J.s(Mockito.any(Runnable.class))).thenAnswer(invocation -> {
        queued.add(invocation.getArgument(0));
        return null;
      });

      feature.onActivate();
      feature.onTick();
      Assertions.assertEquals(1, queued.size());

      feature.onDeactivate();
      feature.onActivate();
      queued.getFirst().run();

      samplers.verify(() -> SamplerHosts.sampler(Mockito.anyString()), Mockito.never());
      Assertions.assertFalse(feature.isIncidentActive());

      feature.onTick();
      Assertions.assertEquals(2, queued.size());
      feature.onDeactivate();
    }
  }
}
