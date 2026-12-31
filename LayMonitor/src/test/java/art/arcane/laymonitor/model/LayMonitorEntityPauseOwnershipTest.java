package art.arcane.laymonitor.model;

import art.arcane.laymonitor.platform.bukkit.BukkitGameEntity;
import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.util.common.scheduling.J;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

class LayMonitorEntityPauseOwnershipTest {
  private static LayMonitor previous;

  @BeforeAll
  static void setUpPlugin() {
    previous = LayMonitor.instance;
    LayMonitor plugin = Mockito.mock(LayMonitor.class);
    Mockito.when(plugin.getName()).thenReturn("LayMonitor");
    Mockito.when(plugin.namespace()).thenReturn("laymonitor");
    LayMonitor.instance = plugin;
  }

  @AfterAll
  static void restorePlugin() {
    LayMonitor.instance = previous;
  }

  @BeforeEach
  void clearManagedStateBeforeTest() throws ReflectiveOperationException {
    managedStates("pauseByEntity").clear();
    managedStates("dozeByEntity").clear();
  }

  @AfterEach
  void clearManagedStateAfterTest() throws ReflectiveOperationException {
    managedStates("pauseByEntity").clear();
    managedStates("dozeByEntity").clear();
  }

  @Test
  void aiRemainsPausedUntilEveryOwnerReleasesIt() {
    AtomicBoolean ai = new AtomicBoolean(true);
    AtomicReference<Byte> marker = new AtomicReference<>();
    LivingEntity entity = livingEntity(ai, marker);

    LayMonitorEntity.requestPause(new BukkitGameEntity(entity), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
    LayMonitorEntity.requestPause(new BukkitGameEntity(entity), LayMonitorEntity.PauseOwner.DYNAMIC_ACTIVATION_RANGE);
    LayMonitorEntity.releasePause(new BukkitGameEntity(entity), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);

    Assertions.assertFalse(ai.get());
    Assertions.assertTrue(LayMonitorEntity.isPausedBy(new BukkitGameEntity(entity), LayMonitorEntity.PauseOwner.DYNAMIC_ACTIVATION_RANGE));

    LayMonitorEntity.releasePause(new BukkitGameEntity(entity), LayMonitorEntity.PauseOwner.DYNAMIC_ACTIVATION_RANGE);

    Assertions.assertTrue(ai.get());
    Assertions.assertNull(marker.get());
  }

  @Test
  void externallyDisabledAiIsNeverClaimedOrEnabled() {
    AtomicBoolean ai = new AtomicBoolean(false);
    AtomicReference<Byte> marker = new AtomicReference<>();
    LivingEntity entity = livingEntity(ai, marker);

    LayMonitorEntity.requestPause(new BukkitGameEntity(entity), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
    LayMonitorEntity.releasePause(new BukkitGameEntity(entity), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);

    Assertions.assertFalse(ai.get());
    Assertions.assertNull(marker.get());
  }

  @Test
  void dutyCycleRestoresOnlyAwarenessOwnedByLayMonitor() {
    AtomicBoolean aware = new AtomicBoolean(true);
    AtomicReference<Byte> marker = new AtomicReference<>();
    PersistentDataContainer container = container(marker);
    Mob mob = Mockito.mock(Mob.class);
    Mockito.when(mob.getUniqueId()).thenReturn(UUID.randomUUID());
    Mockito.when(mob.getPersistentDataContainer()).thenReturn(container);
    Mockito.when(mob.isAware()).thenAnswer(ignored -> aware.get());
    Mockito.doAnswer(invocation -> {
      aware.set(invocation.getArgument(0));
      return null;
    }).when(mob).setAware(Mockito.anyBoolean());

    LayMonitorEntity.requestDoze(new BukkitGameEntity(mob));
    Assertions.assertFalse(aware.get());

    LayMonitorEntity.releaseDoze(new BukkitGameEntity(mob));
    Assertions.assertTrue(aware.get());
    Assertions.assertNull(marker.get());
  }

  @Test
  void unloadRestoresAllOwnersBeforeEntityStateIsSaved() {
    AtomicBoolean ai = new AtomicBoolean(true);
    AtomicBoolean aware = new AtomicBoolean(true);
    Map<NamespacedKey, Byte> markers = new ConcurrentHashMap<>();
    Mob mob = managedMob(UUID.randomUUID(), ai, aware, markers);

    LayMonitorEntity.requestPause(new BukkitGameEntity(mob), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
    LayMonitorEntity.requestPause(new BukkitGameEntity(mob), LayMonitorEntity.PauseOwner.DYNAMIC_ACTIVATION_RANGE);
    LayMonitorEntity.requestDoze(new BukkitGameEntity(mob));
    LayMonitorEntity.releaseManagedState(new BukkitGameEntity(mob));

    Assertions.assertTrue(ai.get());
    Assertions.assertTrue(aware.get());
    Assertions.assertTrue(markers.isEmpty());
    Assertions.assertFalse(LayMonitorEntity.isPausedBy(new BukkitGameEntity(mob), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP));
    Assertions.assertFalse(LayMonitorEntity.isPausedBy(new BukkitGameEntity(mob), LayMonitorEntity.PauseOwner.DYNAMIC_ACTIVATION_RANGE));
  }

  @Test
  void unloadPreservesAiAndAwarenessDisabledBeforeLayMonitorClaimedThem() {
    AtomicBoolean ai = new AtomicBoolean(false);
    AtomicBoolean aware = new AtomicBoolean(false);
    Map<NamespacedKey, Byte> markers = new ConcurrentHashMap<>();
    Mob mob = managedMob(UUID.randomUUID(), ai, aware, markers);

    LayMonitorEntity.requestPause(new BukkitGameEntity(mob), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
    LayMonitorEntity.requestDoze(new BukkitGameEntity(mob));
    LayMonitorEntity.releaseManagedState(new BukkitGameEntity(mob));

    Assertions.assertFalse(ai.get());
    Assertions.assertFalse(aware.get());
    Assertions.assertTrue(markers.isEmpty());
    Mockito.verify(mob, Mockito.never()).setAI(Mockito.anyBoolean());
    Mockito.verify(mob, Mockito.never()).setAware(Mockito.anyBoolean());
  }

  @Test
  void unloadRestoresPersistedClaimsWithoutRuntimeOwnership() {
    AtomicBoolean ai = new AtomicBoolean(false);
    AtomicBoolean aware = new AtomicBoolean(false);
    Map<NamespacedKey, Byte> markers = new ConcurrentHashMap<>();
    markers.put(new NamespacedKey("laymonitor", "laymonitor-paused"), (byte) 1);
    markers.put(new NamespacedKey("laymonitor", "laymonitor-dozing"), (byte) 1);
    Mob mob = managedMob(UUID.randomUUID(), ai, aware, markers);

    LayMonitorEntity.releaseManagedState(new BukkitGameEntity(mob));

    Assertions.assertTrue(ai.get());
    Assertions.assertTrue(aware.get());
    Assertions.assertTrue(markers.isEmpty());
  }

  @Test
  void queuedCleanupCannotReleaseClaimsFromReloadedEntity() {
    UUID entityId = UUID.randomUUID();
    AtomicBoolean ai = new AtomicBoolean(true);
    AtomicBoolean aware = new AtomicBoolean(true);
    Map<NamespacedKey, Byte> markers = new ConcurrentHashMap<>();
    Mob mob = managedMob(entityId, ai, aware, markers);
    ArrayList<Runnable> queued = new ArrayList<>();
    LayMonitorEntity.requestPause(new BukkitGameEntity(mob), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
    LayMonitorEntity.requestDoze(new BukkitGameEntity(mob));

    try (MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      queueOwnedCleanup(scheduling, mob, queued, true);
      LayMonitorEntity.releaseAllManagedState();
      LayMonitorEntity.releaseManagedState(new BukkitGameEntity(mob));
      Mob reloaded = managedMob(entityId, ai, aware, markers);
      LayMonitorEntity.requestPause(new BukkitGameEntity(reloaded), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
      LayMonitorEntity.requestDoze(new BukkitGameEntity(reloaded));
      queued.forEach(Runnable::run);

      Assertions.assertFalse(ai.get());
      Assertions.assertFalse(aware.get());
      Assertions.assertTrue(LayMonitorEntity.isPausedBy(new BukkitGameEntity(reloaded), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP));
      Assertions.assertTrue(LayMonitorEntity.isDozing(new BukkitGameEntity(reloaded)));
      LayMonitorEntity.releaseManagedState(new BukkitGameEntity(reloaded));
    }
  }

  @Test
  void delayedOwnerReleaseCannotRemoveAReacquiredClaim() {
    AtomicBoolean ai = new AtomicBoolean(true);
    AtomicReference<Byte> marker = new AtomicReference<>();
    LivingEntity entity = livingEntity(ai, marker);
    ArrayList<Runnable> queued = new ArrayList<>();

    LayMonitorEntity.requestPause(new BukkitGameEntity(entity), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
    try (MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      queueOwnedCleanup(scheduling, entity, queued, true);

      LayMonitorEntity.releasePauseOwner(LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
      Assertions.assertEquals(1, queued.size());

      LayMonitorEntity.requestPause(new BukkitGameEntity(entity), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
      queued.getFirst().run();
    }

    Assertions.assertFalse(ai.get());
    Assertions.assertEquals((byte) 1, marker.get());
    Assertions.assertTrue(LayMonitorEntity.isPausedBy(new BukkitGameEntity(entity), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP));

    LayMonitorEntity.releasePause(new BukkitGameEntity(entity), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
    Assertions.assertTrue(ai.get());
  }

  @Test
  void delayedStopCleanupCannotRemoveRestartedPauseOrDozeClaims() {
    AtomicBoolean ai = new AtomicBoolean(true);
    AtomicBoolean aware = new AtomicBoolean(true);
    Map<NamespacedKey, Byte> markers = new ConcurrentHashMap<>();
    Mob mob = managedMob(UUID.randomUUID(), ai, aware, markers);
    ArrayList<Runnable> queued = new ArrayList<>();

    LayMonitorEntity.requestPause(new BukkitGameEntity(mob), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
    LayMonitorEntity.requestDoze(new BukkitGameEntity(mob));
    try (MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      queueOwnedCleanup(scheduling, mob, queued, true);

      LayMonitorEntity.releaseAllManagedState();
      Assertions.assertEquals(2, queued.size());

      LayMonitorEntity.requestPause(new BukkitGameEntity(mob), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
      LayMonitorEntity.requestDoze(new BukkitGameEntity(mob));
      queued.forEach(Runnable::run);
    }

    Assertions.assertFalse(ai.get());
    Assertions.assertFalse(aware.get());
    Assertions.assertTrue(LayMonitorEntity.isPausedBy(new BukkitGameEntity(mob), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP));
    Assertions.assertTrue(LayMonitorEntity.isDozing(new BukkitGameEntity(mob)));

    LayMonitorEntity.releasePause(new BukkitGameEntity(mob), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
    LayMonitorEntity.releaseDoze(new BukkitGameEntity(mob));
    Assertions.assertTrue(ai.get());
    Assertions.assertTrue(aware.get());
  }

  @Test
  void sweeperRemovesClearedWeakManagedStateAndReconciliationReleasesMarkers()
      throws ReflectiveOperationException {
    UUID entityId = UUID.randomUUID();
    AtomicBoolean ai = new AtomicBoolean(true);
    AtomicBoolean aware = new AtomicBoolean(true);
    Map<NamespacedKey, Byte> markers = new ConcurrentHashMap<>();
    Mob mob = managedMob(entityId, ai, aware, markers);

    LayMonitorEntity.requestPause(new BukkitGameEntity(mob), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
    LayMonitorEntity.requestDoze(new BukkitGameEntity(mob));
    Map<UUID, Object> pauses = managedStates("pauseByEntity");
    Map<UUID, Object> dozes = managedStates("dozeByEntity");
    clearEntityReference(pauses.get(entityId));
    clearEntityReference(dozes.get(entityId));

    LayMonitorEntity.sweepScratch();

    Assertions.assertFalse(pauses.containsKey(entityId));
    Assertions.assertFalse(dozes.containsKey(entityId));
    LayMonitorEntity.reconcileManagedState(new BukkitGameEntity(mob));
    Assertions.assertTrue(ai.get());
    Assertions.assertTrue(aware.get());
    Assertions.assertFalse(LayMonitorEntity.isPaused(new BukkitGameEntity(mob)));
    Assertions.assertFalse(LayMonitorEntity.isDozing(new BukkitGameEntity(mob)));
  }

  @Test
  void failedOwnedSchedulingDiscardsOnlyTheCapturedClaim() {
    AtomicBoolean ai = new AtomicBoolean(true);
    AtomicReference<Byte> marker = new AtomicReference<>();
    LivingEntity entity = livingEntity(ai, marker);
    ArrayList<Runnable> queued = new ArrayList<>();

    LayMonitorEntity.requestPause(new BukkitGameEntity(entity), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
    try (MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      queueOwnedCleanup(scheduling, entity, queued, false);
      LayMonitorEntity.releaseAllManagedState();
    }

    Assertions.assertTrue(queued.isEmpty());
    Assertions.assertFalse(LayMonitorEntity.isPausedBy(new BukkitGameEntity(entity), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP));
    Assertions.assertFalse(ai.get());
    LayMonitorEntity.reconcileManagedState(new BukkitGameEntity(entity));
    Assertions.assertTrue(ai.get());
    Assertions.assertNull(marker.get());
  }

  @Test
  void managedCleanupSubmissionsAreBoundedPerDrain() {
    ArrayList<LivingEntity> entities = new ArrayList<>();
    for (int i = 0; i < 300; i++) {
      LivingEntity entity = livingEntity(new AtomicBoolean(true), new AtomicReference<>());
      entities.add(entity);
      LayMonitorEntity.requestPause(new BukkitGameEntity(entity), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
    }
    ArrayList<Runnable> operations = new ArrayList<>();

    try (MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      scheduling.when(J::isFoliaThreading).thenReturn(true);
      scheduling.when(() -> J.isOwnedByCurrentRegion(Mockito.any(Entity.class))).thenReturn(false);
      scheduling.when(() -> J.runEntity(
          Mockito.any(Entity.class),
          Mockito.any(Runnable.class),
          Mockito.eq(0),
          Mockito.any(Runnable.class)
      )).thenAnswer(invocation -> {
        operations.add(invocation.getArgument(1));
        return true;
      });

      LayMonitorEntity.releasePauseOwner(LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);

      Assertions.assertEquals(256, operations.size());
      new ArrayList<>(operations).forEach(Runnable::run);
      Assertions.assertEquals(300, operations.size());
      new ArrayList<>(operations.subList(256, 300)).forEach(Runnable::run);

      Assertions.assertTrue(LayMonitorEntity.awaitManagedCleanup(0L));
    }
  }

  @Test
  void retirementFollowedByRejectedSubmissionCompletesExactlyOnce() {
    AtomicBoolean ai = new AtomicBoolean(true);
    AtomicReference<Byte> marker = new AtomicReference<>();
    LivingEntity entity = livingEntity(ai, marker);
    LayMonitorEntity.requestPause(new BukkitGameEntity(entity), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);

    try (MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      scheduling.when(J::isFoliaThreading).thenReturn(true);
      scheduling.when(() -> J.isOwnedByCurrentRegion(entity)).thenReturn(false);
      scheduling.when(() -> J.runEntity(
          Mockito.eq(entity),
          Mockito.any(Runnable.class),
          Mockito.eq(0),
          Mockito.any(Runnable.class)
      )).thenAnswer(invocation -> {
        Runnable retired = invocation.getArgument(3);
        retired.run();
        return false;
      });

      LayMonitorEntity.releasePauseOwner(LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);

      Assertions.assertTrue(LayMonitorEntity.awaitManagedCleanup(0L));
    }

    Assertions.assertFalse(LayMonitorEntity.isPausedBy(new BukkitGameEntity(entity), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP));
    Assertions.assertFalse(ai.get());
    LayMonitorEntity.reconcileManagedState(new BukkitGameEntity(entity));
    Assertions.assertTrue(ai.get());
  }

  @Test
  void stoppingReleaseAbandonsCleanupTheHaltedSchedulerNeverRuns() {
    AtomicBoolean ai = new AtomicBoolean(true);
    AtomicReference<Byte> marker = new AtomicReference<>();
    LivingEntity entity = livingEntity(ai, marker);
    ArrayList<Runnable> stranded = new ArrayList<>();
    LayMonitorEntity.requestPause(new BukkitGameEntity(entity), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
    Assertions.assertFalse(ai.get());

    try (MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      scheduling.when(J::isFoliaThreading).thenReturn(true);
      scheduling.when(() -> J.isOwnedByCurrentRegion(entity)).thenReturn(false);
      scheduling.when(() -> J.runEntity(
          Mockito.eq(entity),
          Mockito.any(Runnable.class),
          Mockito.eq(0),
          Mockito.any(Runnable.class)
      )).thenAnswer(invocation -> {
        stranded.add(invocation.getArgument(1));
        return true;
      });
      LayMonitorEntity.releasePauseOwner(LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP);
      Assertions.assertEquals(1, stranded.size());
      Assertions.assertFalse(LayMonitorEntity.awaitManagedCleanup(0L));

      scheduling.when(J::isServerStopping).thenReturn(true);
      scheduling.when(() -> J.isOwnedByCurrentRegion(entity)).thenReturn(true);
      long started = System.nanoTime();
      LayMonitorEntity.releaseAllManagedState();
      boolean drained = LayMonitorEntity.awaitManagedCleanup(30_000L);
      long elapsedMillis = (System.nanoTime() - started) / 1_000_000L;

      Assertions.assertTrue(drained);
      Assertions.assertTrue(elapsedMillis < 1_000L, "stop waited " + elapsedMillis + "ms on a halted scheduler");
      Assertions.assertTrue(ai.get());
      Assertions.assertNull(marker.get());
      Assertions.assertEquals(1, stranded.size());

      stranded.forEach(Runnable::run);
      Assertions.assertTrue(LayMonitorEntity.awaitManagedCleanup(0L));
      Assertions.assertTrue(ai.get());
    }
  }

  private LivingEntity livingEntity(AtomicBoolean ai, AtomicReference<Byte> marker) {
    PersistentDataContainer container = container(marker);
    LivingEntity entity = Mockito.mock(LivingEntity.class);
    Mockito.when(entity.getUniqueId()).thenReturn(UUID.randomUUID());
    Mockito.when(entity.getPersistentDataContainer()).thenReturn(container);
    Mockito.when(entity.hasAI()).thenAnswer(ignored -> ai.get());
    Mockito.doAnswer(invocation -> {
      ai.set(invocation.getArgument(0));
      return null;
    }).when(entity).setAI(Mockito.anyBoolean());
    return entity;
  }

  private PersistentDataContainer container(AtomicReference<Byte> marker) {
    PersistentDataContainer container = Mockito.mock(PersistentDataContainer.class);
    Mockito.when(container.get(Mockito.any(NamespacedKey.class), Mockito.eq(PersistentDataType.BYTE)))
        .thenAnswer(ignored -> marker.get());
    Mockito.doAnswer(invocation -> {
      marker.set(invocation.getArgument(2));
      return null;
    }).when(container).set(
        Mockito.any(NamespacedKey.class),
        Mockito.eq(PersistentDataType.BYTE),
        Mockito.anyByte()
    );
    Mockito.doAnswer(invocation -> {
      marker.set(null);
      return null;
    }).when(container).remove(Mockito.any(NamespacedKey.class));
    return container;
  }

  private Mob managedMob(
      UUID entityId,
      AtomicBoolean ai,
      AtomicBoolean aware,
      Map<NamespacedKey, Byte> markers
  ) {
    PersistentDataContainer container = container(markers);
    Mob mob = Mockito.mock(Mob.class);
    Mockito.when(mob.getUniqueId()).thenReturn(entityId);
    Mockito.when(mob.getPersistentDataContainer()).thenReturn(container);
    Mockito.when(mob.hasAI()).thenAnswer(ignored -> ai.get());
    Mockito.doAnswer(invocation -> {
      ai.set(invocation.getArgument(0));
      return null;
    }).when(mob).setAI(Mockito.anyBoolean());
    Mockito.when(mob.isAware()).thenAnswer(ignored -> aware.get());
    Mockito.doAnswer(invocation -> {
      aware.set(invocation.getArgument(0));
      return null;
    }).when(mob).setAware(Mockito.anyBoolean());
    return mob;
  }

  private PersistentDataContainer container(Map<NamespacedKey, Byte> markers) {
    PersistentDataContainer container = Mockito.mock(PersistentDataContainer.class);
    Mockito.when(container.get(Mockito.any(NamespacedKey.class), Mockito.eq(PersistentDataType.BYTE)))
        .thenAnswer(invocation -> markers.get(invocation.getArgument(0)));
    Mockito.doAnswer(invocation -> {
      markers.put(invocation.getArgument(0), invocation.getArgument(2));
      return null;
    }).when(container).set(
        Mockito.any(NamespacedKey.class),
        Mockito.eq(PersistentDataType.BYTE),
        Mockito.anyByte()
    );
    Mockito.doAnswer(invocation -> {
      markers.remove(invocation.getArgument(0));
      return null;
    }).when(container).remove(Mockito.any(NamespacedKey.class));
    return container;
  }

  private void queueOwnedCleanup(
      MockedStatic<J> scheduling,
      LivingEntity entity,
      ArrayList<Runnable> queued,
      boolean accepted
  ) {
    scheduling.when(J::isFoliaThreading).thenReturn(true);
    scheduling.when(() -> J.isOwnedByCurrentRegion(entity)).thenReturn(false);
    scheduling.when(() -> J.runEntity(
        Mockito.eq(entity),
        Mockito.any(Runnable.class),
        Mockito.eq(0),
        Mockito.any(Runnable.class)
    )).thenAnswer(invocation -> {
      if (accepted) {
        queued.add(invocation.getArgument(1));
      }
      return accepted;
    });
  }

  @SuppressWarnings("unchecked")
  private Map<UUID, Object> managedStates(String fieldName) throws ReflectiveOperationException {
    Field field = LayMonitorEntity.class.getDeclaredField(fieldName);
    field.setAccessible(true);
    return (Map<UUID, Object>) field.get(null);
  }

  private void clearEntityReference(Object state) throws ReflectiveOperationException {
    Method entity = state.getClass().getDeclaredMethod("entity");
    entity.setAccessible(true);
    WeakReference<?> reference = (WeakReference<?>) entity.invoke(state);
    reference.clear();
  }
}
