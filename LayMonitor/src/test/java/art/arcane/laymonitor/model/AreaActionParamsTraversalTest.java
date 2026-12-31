package art.arcane.laymonitor.model;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.core.controller.ObserverController;
import art.arcane.laymonitor.core.controller.ObserverController.LoadedChunkCursor;
import art.arcane.laymonitor.core.controller.ObserverController.LoadedChunkTarget;
import art.arcane.laymonitor.util.common.scheduling.Ticker;
import org.bukkit.Bukkit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AreaActionParamsTraversalTest {
  private LayMonitor previous;

  @BeforeEach
  void setUp() {
    previous = LayMonitor.instance;
    LayMonitor plugin = Mockito.mock(LayMonitor.class);
    Mockito.when(plugin.getTicker()).thenReturn(Mockito.mock(Ticker.class));
    LayMonitor.instance = plugin;
  }

  @AfterEach
  void tearDown() {
    LayMonitor.instance = previous;
  }

  @Test
  void observerCursorStreamsHundredThousandCoordinatesWithoutChunkHandles() throws Exception {
    ObserverController observer = new ObserverController();
    UUID worldId = UUID.randomUUID();
    try (MockedStatic<Bukkit> bukkit = Mockito.mockStatic(Bukkit.class)) {
      bukkit.when(Bukkit::getWorlds).thenReturn(List.of());
      observer.start();
    }

    Method indexCoordinate = ObserverController.class.getDeclaredMethod(
        "indexLoadedChunkCoordinate",
        UUID.class,
        int.class,
        int.class,
        boolean.class,
        nestedClass(observer, "InitialLoadedChunkSeed")
    );
    indexCoordinate.setAccessible(true);
    for (int index = 0; index < 100_000; index++) {
      indexCoordinate.invoke(observer, worldId, index, -index, true, null);
    }

    LoadedChunkCursor cursor = observer.openLoadedChunkCursor(worldId);
    assertEquals(100_000, cursor.estimatedTotal());
    Set<LoadedChunkTarget> seen = new HashSet<>(131_072);
    List<LoadedChunkTarget> wave;
    do {
      wave = cursor.next(Integer.MAX_VALUE);
      assertTrue(wave.size() <= 256);
      seen.addAll(wave);
    } while (!wave.isEmpty());

    assertEquals(100_000, seen.size());
    observer.stop();
  }

  private static Class<?> nestedClass(Object owner, String simpleName) {
    for (Class<?> type : owner.getClass().getDeclaredClasses()) {
      if (type.getSimpleName().equals(simpleName)) {
        return type;
      }
    }
    throw new IllegalStateException("Missing nested class " + simpleName);
  }
}
