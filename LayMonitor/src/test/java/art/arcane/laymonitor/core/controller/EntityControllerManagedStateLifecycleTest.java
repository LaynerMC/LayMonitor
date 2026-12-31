package art.arcane.laymonitor.core.controller;

import art.arcane.laymonitor.platform.bukkit.BukkitGameEntity;
import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.protect.internal.ProtectionGuards;
import art.arcane.laymonitor.model.LayMonitorEntity;
import art.arcane.laymonitor.util.common.scheduling.J;
import art.arcane.laymonitor.util.project.world.EntityKiller;
import art.arcane.laymonitor.util.project.world.WorldEntitySnapshots;
import art.arcane.volmlib.util.scheduling.Looper;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;

class EntityControllerManagedStateLifecycleTest {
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

  @Test
  void loadedEntitiesReconcileProtectionCountdownAndManagedPauseState() {
    Entity entity = Mockito.mock(Entity.class);
    EntitiesLoadEvent event = Mockito.mock(EntitiesLoadEvent.class);
    Mockito.when(event.getEntities()).thenReturn(List.of(entity));

    try (MockedStatic<ProtectionGuards> protection = Mockito.mockStatic(ProtectionGuards.class);
         MockedStatic<EntityKiller> killers = Mockito.mockStatic(EntityKiller.class);
         MockedStatic<LayMonitorEntity> managed = Mockito.mockStatic(LayMonitorEntity.class)) {
      new EntityController().on(event);

      protection.verify(() -> ProtectionGuards.hydrate(entity));
      killers.verify(() -> EntityKiller.reconcile(entity));
      managed.verify(() -> LayMonitorEntity.reconcileManagedState(new BukkitGameEntity(entity)));
    }
  }

  @Test
  void unloadingEntitiesRestoreManagedStateBeforeTheEventReturns() {
    Entity entity = Mockito.mock(Entity.class);
    EntitiesUnloadEvent event = Mockito.mock(EntitiesUnloadEvent.class);
    Mockito.when(event.getEntities()).thenReturn(List.of(entity));

    try (MockedStatic<LayMonitorEntity> managed = Mockito.mockStatic(LayMonitorEntity.class);
         MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      scheduling.when(J::isFoliaThreading).thenReturn(true);

      new EntityController().on(event);

      managed.verify(() -> LayMonitorEntity.releaseManagedState(new BukkitGameEntity(entity)));
      scheduling.verifyNoInteractions();
    }
  }

  @Test
  void stopReleasesKillerAndManagedEntityOwnership() {
    EntityController controller = new EntityController();

    try (MockedStatic<EntityKiller> killers = Mockito.mockStatic(EntityKiller.class);
         MockedStatic<LayMonitorEntity> managed = Mockito.mockStatic(LayMonitorEntity.class)) {
      killers.when(() -> EntityKiller.stopAll(Mockito.anyLong())).thenReturn(true);
      managed.when(() -> LayMonitorEntity.awaitManagedCleanup(Mockito.anyLong())).thenReturn(true);

      controller.stop();

      killers.verify(() -> EntityKiller.stopAll(30_000L));
      managed.verify(LayMonitorEntity::releaseAllManagedState);
      managed.verify(() -> LayMonitorEntity.awaitManagedCleanup(30_000L));
      managed.verify(LayMonitorEntity::clearScratch);
    }
  }

  @Test
  void stopPropagatesManagedCleanupFailureAfterClearingScratch() {
    EntityController controller = new EntityController();

    try (MockedStatic<EntityKiller> killers = Mockito.mockStatic(EntityKiller.class);
         MockedStatic<LayMonitorEntity> managed = Mockito.mockStatic(LayMonitorEntity.class)) {
      killers.when(() -> EntityKiller.stopAll(Mockito.anyLong())).thenReturn(true);
      managed.when(() -> LayMonitorEntity.awaitManagedCleanup(Mockito.anyLong())).thenReturn(false);

      IllegalStateException failure = Assertions.assertThrows(
          IllegalStateException.class,
          controller::stop
      );

      Assertions.assertTrue(failure.getMessage().contains("did not drain"));
      killers.verify(() -> EntityKiller.stopAll(30_000L));
      managed.verify(LayMonitorEntity::releaseAllManagedState);
      managed.verify(LayMonitorEntity::clearScratch);
    }
  }

  @Test
  void stopPropagatesKillerCleanupFailureAfterManagedCleanup() {
    EntityController controller = new EntityController();

    try (MockedStatic<EntityKiller> killers = Mockito.mockStatic(EntityKiller.class);
         MockedStatic<LayMonitorEntity> managed = Mockito.mockStatic(LayMonitorEntity.class)) {
      killers.when(() -> EntityKiller.stopAll(Mockito.anyLong())).thenReturn(false);
      managed.when(() -> LayMonitorEntity.awaitManagedCleanup(Mockito.anyLong())).thenReturn(true);

      IllegalStateException failure = Assertions.assertThrows(
          IllegalStateException.class,
          controller::stop
      );

      Assertions.assertTrue(failure.getMessage().contains("did not drain"));
      killers.verify(() -> EntityKiller.stopAll(30_000L));
      managed.verify(LayMonitorEntity::releaseAllManagedState);
      managed.verify(() -> LayMonitorEntity.awaitManagedCleanup(30_000L));
      managed.verify(LayMonitorEntity::clearScratch);
    }
  }

  @Test
  void nonFoliaPostStartDoesNotScheduleAFullLoadedEntityReconciliation() {
    EntityController controller = new EntityController();
    Looper looper = Mockito.mock(Looper.class);
    controller.setLooper(looper);
    List<Runnable> queued = new ArrayList<>();

    try (MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      scheduling.when(J::isFoliaThreading).thenReturn(false);
      scheduling.when(() -> J.s(Mockito.any(Runnable.class))).thenAnswer(invocation -> {
        queued.add(invocation.getArgument(0));
        return null;
      });

      controller.postStart();

      Mockito.verify(looper).start();
      Assertions.assertTrue(queued.isEmpty());
    }
  }

  @Test
  void foliaJoinReconcilesThePlayerAndNearbyEntitiesOnOwnedSchedulers() {
    EntityController controller = new EntityController();
    Player player = Mockito.mock(Player.class);
    Entity nearby = Mockito.mock(Entity.class);
    PlayerJoinEvent event = Mockito.mock(PlayerJoinEvent.class);
    Mockito.when(event.getPlayer()).thenReturn(player);
    Mockito.when(player.isOnline()).thenReturn(true);
    Mockito.when(player.getNearbyEntities(48, 32, 48)).thenReturn(List.of(nearby));

    try (MockedStatic<J> scheduling = Mockito.mockStatic(J.class);
         MockedStatic<EntityKiller> killers = Mockito.mockStatic(EntityKiller.class);
         MockedStatic<LayMonitorEntity> managed = Mockito.mockStatic(LayMonitorEntity.class)) {
      scheduling.when(J::isFoliaThreading).thenReturn(true);
      scheduling.when(() -> J.isOwnedByCurrentRegion(Mockito.any(Entity.class))).thenReturn(true);
      scheduling.when(() -> J.runEntity(Mockito.eq(player), Mockito.any(Runnable.class))).thenAnswer(invocation -> {
        Runnable task = invocation.getArgument(1);
        task.run();
        return true;
      });

      controller.on(event);

      killers.verify(() -> EntityKiller.reconcile(player));
      killers.verify(() -> EntityKiller.reconcile(nearby));
      managed.verify(() -> LayMonitorEntity.reconcileManagedState(new BukkitGameEntity(player)));
      managed.verify(() -> LayMonitorEntity.reconcileManagedState(new BukkitGameEntity(nearby)));
    }
  }
}
