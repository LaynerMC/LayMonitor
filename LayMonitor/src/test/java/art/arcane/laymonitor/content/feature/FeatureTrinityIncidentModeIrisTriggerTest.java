package art.arcane.laymonitor.content.feature;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.sampler.Sampler;
import art.arcane.laymonitor.content.sampler.SamplerTickTime;
import art.arcane.laymonitor.core.controller.IncidentController;
import art.arcane.laymonitor.core.controller.IntegrationController;
import art.arcane.laymonitor.core.incident.IncidentEvidence;
import art.arcane.laymonitor.core.incident.IncidentRecord;
import art.arcane.laymonitor.core.integration.RemoteSamplerBridge;
import art.arcane.laymonitor.util.common.scheduling.J;
import art.arcane.volmlib.integration.IntegrationMetricSample;
import art.arcane.volmlib.integration.IntegrationMetricSchema;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import art.arcane.laymonitor.core.controller.SampleController;

import java.lang.reflect.Field;
import java.util.List;

class FeatureTrinityIncidentModeIrisTriggerTest {
  @Test
  void pregenAtTheInFlightThresholdEngagesDuringServerPressure() throws ReflectiveOperationException {
    TrinityRun run = tick(new FeatureTrinityIncidentMode(), 70D, 4D);

    Assertions.assertTrue(run.engaged());
    IncidentRecord started = run.record();
    Assertions.assertTrue(started.cause().startsWith("Iris pregenerator in-flight chunk requests"), started.cause());
    IncidentEvidence iris = evidence(started, IntegrationMetricSchema.IRIS_PREGEN_QUEUE);
    Assertions.assertTrue(iris.available());
    Assertions.assertEquals(4D, iris.value());
    Assertions.assertEquals(4D, iris.minimum());
  }

  @Test
  void pregenBelowTheInFlightThresholdDoesNotEngage() throws ReflectiveOperationException {
    Assertions.assertFalse(tick(new FeatureTrinityIncidentMode(), 70D, 3D).engaged());
  }

  @Test
  void throttledPregenAtTheIrisAdaptiveFloorStillCountsAsIrisPressure() throws ReflectiveOperationException {
    Assertions.assertTrue(tick(new FeatureTrinityIncidentMode(), 70D, 8D).engaged());
  }

  @Test
  void idlePregenNeverEngagesEvenWithAZeroThreshold() throws ReflectiveOperationException {
    FeatureTrinityIncidentMode feature = new FeatureTrinityIncidentMode();
    setInt(feature, "enterIrisPregenInFlight", 0);

    Assertions.assertFalse(tick(feature, 70D, 0D).engaged());
    Assertions.assertFalse(tick(feature, 70D, -1D).engaged());
  }

  @Test
  void oversizedThresholdClampsToTheLargestIrisConcurrencyCap() throws ReflectiveOperationException {
    FeatureTrinityIncidentMode feature = new FeatureTrinityIncidentMode();
    setInt(feature, "enterIrisPregenInFlight", 5_000);

    TrinityRun run = tick(feature, 70D, 256D);

    Assertions.assertTrue(run.engaged());
    Assertions.assertEquals(256D, evidence(run.record(), IntegrationMetricSchema.IRIS_PREGEN_QUEUE).minimum());
  }

  @Test
  void saturatedPregenWithoutServerPressureDoesNotEngage() throws ReflectiveOperationException {
    Assertions.assertFalse(tick(new FeatureTrinityIncidentMode(), 40D, 256D).engaged());
  }

  private static TrinityRun tick(FeatureTrinityIncidentMode feature, double tickMs, double pregenInFlight)
      throws ReflectiveOperationException {
    Sampler tickSampler = Mockito.mock(Sampler.class);
    Mockito.when(tickSampler.sample()).thenReturn(tickMs);
    RemoteSamplerBridge bridge = Mockito.mock(RemoteSamplerBridge.class);
    IntegrationMetricSample pregen = Mockito.mock(IntegrationMetricSample.class);
    Mockito.when(pregen.valueOr(Mockito.anyDouble())).thenReturn(pregenInFlight);
    Mockito.when(bridge.getSample("iris", IntegrationMetricSchema.IRIS_PREGEN_QUEUE)).thenReturn(pregen);
    IntegrationController integration = Mockito.mock(IntegrationController.class);
    Mockito.when(integration.getRemoteSamplerBridge()).thenReturn(bridge);
    IncidentController incidents = Mockito.mock(IncidentController.class);

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class);
         MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      laymonitor.when(() -> LayMonitor.sampler(SamplerTickTime.ID)).thenReturn(tickSampler);
      SampleController samplers = Mockito.mock(SampleController.class);
      Mockito.when(samplers.getSampler(SamplerTickTime.ID)).thenReturn(tickSampler);
      laymonitor.when(() -> LayMonitor.controller(SampleController.class)).thenReturn(samplers);
      laymonitor.when(() -> LayMonitor.controller(IntegrationController.class)).thenReturn(integration);
      laymonitor.when(() -> LayMonitor.controller(IncidentController.class)).thenReturn(incidents);
      feature.onActivate();
      feature.onTick();
    }

    ArgumentCaptor<IncidentRecord> records = ArgumentCaptor.forClass(IncidentRecord.class);
    Mockito.verify(incidents, Mockito.atLeast(0)).record(records.capture());
    List<IncidentRecord> captured = records.getAllValues();
    IncidentRecord started = null;
    for (IncidentRecord record : captured) {
      if ("STARTED".equals(record.phase())) {
        started = record;
      }
    }
    return new TrinityRun(getBoolean(feature, "engaged"), started);
  }

  private static IncidentEvidence evidence(IncidentRecord record, String metricId) {
    for (IncidentEvidence evidence : record.evidence()) {
      if (metricId.equals(evidence.metricId())) {
        return evidence;
      }
    }
    throw new AssertionError("No evidence for " + metricId + " in " + record.evidence());
  }

  private static void setInt(Object owner, String name, int value) throws ReflectiveOperationException {
    Field field = owner.getClass().getDeclaredField(name);
    field.setAccessible(true);
    field.setInt(owner, value);
  }

  private static boolean getBoolean(Object owner, String name) throws ReflectiveOperationException {
    Field field = owner.getClass().getDeclaredField(name);
    field.setAccessible(true);
    return field.getBoolean(owner);
  }

  private record TrinityRun(boolean engaged, IncidentRecord record) {
  }
}
