package art.arcane.laymonitor.content.feature;

import art.arcane.laymonitor.core.controller.LoadedChunkCoordinate;
import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.telemetry.heatmap.HeatmapWorldRef;
import art.arcane.laymonitor.core.controller.ObserverController;
import art.arcane.laymonitor.model.SampledChunk;
import art.arcane.laymonitor.util.common.scheduling.Ticker;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

class FeatureTickSpikeOriginReplayMapTest {
  private LayMonitor previous;

  @BeforeEach
  void setUp() {
    previous = LayMonitor.instance;
    LayMonitor plugin = Mockito.mock(LayMonitor.class);
    Mockito.when(plugin.getName()).thenReturn("LayMonitor");
    Mockito.when(plugin.namespace()).thenReturn("laymonitor");
    Mockito.when(plugin.getTicker()).thenReturn(Mockito.mock(Ticker.class));
    LayMonitor.instance = plugin;
  }

  @AfterEach
  void tearDown() {
    LayMonitor.instance = previous;
  }

  @Test
  void paperCaptureQueriesOnlyTheIndexedRadiusWithoutLoadedChunkEnumeration() throws Exception {
    UUID worldId = UUID.randomUUID();
    SampledChunk worst = Mockito.mock(SampledChunk.class);
    ObserverController observer = Mockito.mock(ObserverController.class);
    Mockito.when(worst.getWorldId()).thenReturn(worldId);
    Mockito.when(worst.getWorldKey()).thenReturn("minecraft:test");
    Mockito.when(worst.getChunkX()).thenReturn(40);
    Mockito.when(worst.getChunkZ()).thenReturn(-20);
    Mockito.when(observer.absoluteWorst()).thenReturn(worst);
    Mockito.when(observer.loadedChunkCoordinatesInRadius(worldId, 40, -20, 3)).thenReturn(List.of(
        new LoadedChunkCoordinate(40, -20),
        new LoadedChunkCoordinate(41, -20),
        new LoadedChunkCoordinate(40, -18)
    ));
    Mockito.when(observer.sampledChunk(Mockito.eq("minecraft:test"), Mockito.anyInt(), Mockito.anyInt()))
        .thenReturn(Optional.empty());

    FeatureTickSpikeOriginReplayMap feature = new FeatureTickSpikeOriginReplayMap();
    feature.onActivate();
    Method capture = FeatureTickSpikeOriginReplayMap.class.getDeclaredMethod(
        "captureSpike",
        long.class,
        double.class
    );
    capture.setAccessible(true);
    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class)) {
      laymonitor.when(() -> LayMonitor.controller(ObserverController.class)).thenReturn(observer);
      capture.invoke(feature, 1_000L, 80D);
    }

    Mockito.verify(observer).loadedChunkCoordinatesInRadius(worldId, 40, -20, 3);
    Mockito.verify(observer, Mockito.times(3)).sampledChunk(
        Mockito.eq("minecraft:test"),
        Mockito.anyInt(),
        Mockito.anyInt()
    );
    HeatmapWorldRef worldRef = new HeatmapWorldRef(
        worldId,
        "minecraft:test",
        "test",
        0,
        0,
        0D,
        0D,
        60_000_000D
    );
    Assertions.assertTrue(feature.scoreChunk(worldRef, 40, -20) > 0D);
    Assertions.assertEquals(0D, feature.scoreChunk(worldRef, 44, -20));
  }
}
