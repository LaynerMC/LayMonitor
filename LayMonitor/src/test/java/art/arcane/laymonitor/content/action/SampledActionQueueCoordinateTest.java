package art.arcane.laymonitor.content.action;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.sampler.Sampler;
import art.arcane.laymonitor.content.sampler.SamplerHopperUpdates;
import art.arcane.laymonitor.core.controller.ObserverController;
import art.arcane.laymonitor.core.controller.SampleController;
import art.arcane.laymonitor.core.controller.NearbyPlayerIndexController;
import art.arcane.laymonitor.model.SampledChunk;
import art.arcane.laymonitor.model.SampledServer;
import art.arcane.laymonitor.model.SampledWorld;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

class SampledActionQueueCoordinateTest {
  @Test
  void sampledQueueBuildersUseCoordinatesWithoutResolvingLiveWorldState() throws Exception {
    World world = Mockito.mock(World.class);
    Mockito.when(world.getUID()).thenReturn(UUID.randomUUID());
    Mockito.when(world.getKey()).thenReturn(NamespacedKey.minecraft("action_queue_identity"));

    SampledServer sampledServer = new SampledServer();
    SampledWorld sampledWorld = sampledServer.getWorld(world);
    SampledChunk sampledChunk = sampledWorld.getChunk(7, -9);
    sampledChunk.get("entities").set(120D);
    sampledChunk.get(SamplerHopperUpdates.ID).set(80D);
    ObserverController observer = Mockito.mock(ObserverController.class);
    Mockito.when(observer.getSampled()).thenReturn(sampledServer);
    Sampler hopperSampler = Mockito.mock(Sampler.class);
    Mockito.clearInvocations(world);

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      laymonitor.when(() -> LayMonitor.controller(ObserverController.class)).thenReturn(observer);
      laymonitor.when(() -> LayMonitor.sampler(SamplerHopperUpdates.ID)).thenReturn(hopperSampler);
      SampleController samples = Mockito.mock(SampleController.class);
      Mockito.when(samples.getSampler(SamplerHopperUpdates.ID)).thenReturn(hopperSampler);
      laymonitor.when(() -> LayMonitor.controller(SampleController.class)).thenReturn(samples);

      ActionPrewarmCriticalChunks.Params prewarmParams = ActionPrewarmCriticalChunks.Params.builder()
          .includePlayerChunks(false)
          .build();
      Method prewarmQueue = ActionPrewarmCriticalChunks.class.getDeclaredMethod(
          "buildQueue", ActionPrewarmCriticalChunks.Params.class);
      prewarmQueue.setAccessible(true);
      List<?> prewarm = (List<?>) prewarmQueue.invoke(new ActionPrewarmCriticalChunks(), prewarmParams);

      ActionHopperNetworkNormalize.Params hopperParams = ActionHopperNetworkNormalize.Params.builder()
          .minimumHopperUpdatesPerChunk(1D)
          .build();
      List<?> hopper = invokeQueue(new ActionHopperNetworkNormalize(), "buildQueueSync", hopperParams);

      ActionTrimEntitiesByAgePriority.Params trimParams = ActionTrimEntitiesByAgePriority.Params.builder().build();
      List<?> trim = invokeQueue(new ActionTrimEntitiesByAgePriority(), "buildQueueSync", trimParams);

      ActionQuarantineHotChunks.Params quarantineParams = ActionQuarantineHotChunks.Params.builder()
          .minimumChunkScore(1D)
          .build();
      invokePrepare(new ActionQuarantineHotChunks(), quarantineParams);

      Assertions.assertFalse(prewarm.isEmpty());
      Assertions.assertFalse(hopper.isEmpty());
      Assertions.assertFalse(trim.isEmpty());
      Assertions.assertFalse(quarantineParams.getQueue().isEmpty());
      Mockito.verifyNoInteractions(world);
    }
  }

  private static List<?> invokeQueue(Object action, String methodName, Object params) throws Exception {
    Method method = action.getClass().getDeclaredMethod(methodName, params.getClass());
    method.setAccessible(true);
    return (List<?>) method.invoke(action, params);
  }

  private static void invokePrepare(ActionQuarantineHotChunks action, ActionQuarantineHotChunks.Params params)
      throws Exception {
    Method method = ActionQuarantineHotChunks.class.getDeclaredMethod("prepare", params.getClass());
    method.setAccessible(true);
    method.invoke(action, params);
  }
}
