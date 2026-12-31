package art.arcane.laymonitor.content.feature;

import art.arcane.laymonitor.platform.GameEntity;
import art.arcane.laymonitor.platform.bukkit.BukkitGameEntity;
import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.sampler.Sampler;
import art.arcane.laymonitor.content.sampler.SamplerTickTime;
import art.arcane.laymonitor.core.controller.EntityController;
import art.arcane.laymonitor.core.controller.SampleController;
import art.arcane.laymonitor.model.LayMonitorEntity;
import art.arcane.laymonitor.platform.GameEntity;
import art.arcane.laymonitor.platform.bukkit.BukkitGameEntity;
import art.arcane.laymonitor.util.common.scheduling.J;
import art.arcane.laymonitor.util.project.world.NearbyEntitySampler;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.util.BoundingBox;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityTargetEvent;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

class FeatureAdaptiveEntitySleepLifecycleTest {
  static {
    if (LayMonitor.instance == null) {
      LayMonitor laymonitor = Mockito.mock(LayMonitor.class);
      Mockito.when(laymonitor.getName()).thenReturn("laymonitor");
      Mockito.when(laymonitor.namespace()).thenReturn("laymonitor");
      LayMonitor.instance = laymonitor;
    }
  }

  private static SampleController samples(Sampler sampler) {
    return Mockito.mock(SampleController.class, invocation ->
        "getSampler".equals(invocation.getMethod().getName()) && SamplerTickTime.ID.equals(invocation.getArgument(0))
            ? sampler
            : Mockito.RETURNS_DEFAULTS.answer(invocation));
  }

  @Test
  void staleMainScanCannotRunOrClearTheReloadedGenerationQueue() {
    FeatureAdaptiveEntitySleep feature = new FeatureAdaptiveEntitySleep();
    Sampler sampler = Mockito.mock(Sampler.class);
    List<Runnable> queued = new ArrayList<>();
    Mockito.when(sampler.sample()).thenReturn(50D);

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class);
         MockedStatic<J> scheduling = Mockito.mockStatic(J.class);
         MockedStatic<Bukkit> bukkit = Mockito.mockStatic(Bukkit.class);
         MockedStatic<LayMonitorEntity> managed = Mockito.mockStatic(LayMonitorEntity.class)) {
      laymonitor.when(() -> LayMonitor.controller(SampleController.class)).thenReturn(samples(sampler));
      scheduling.when(J::isFoliaThreading).thenReturn(false);
      scheduling.when(() -> J.s(Mockito.any(Runnable.class))).thenAnswer(invocation -> {
        queued.add(invocation.getArgument(0));
        return null;
      });
      bukkit.when(Bukkit::getWorlds).thenReturn(List.of());

      feature.onActivate();
      feature.onTick();
      feature.onDeactivate();
      feature.onActivate();
      feature.onTick();

      Assertions.assertEquals(2, queued.size());
      queued.getFirst().run();
      feature.onTick();

      Assertions.assertEquals(2, queued.size());
      managed.verify(() -> LayMonitorEntity.requestPause(
          Mockito.any(GameEntity.class),
          Mockito.eq(LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP)
      ), Mockito.never());
      managed.verify(() -> LayMonitorEntity.requestDoze(Mockito.any(GameEntity.class)), Mockito.never());
      feature.onDeactivate();
    }
  }

  @Test
  void staleFoliaAnchorCannotInspectPlayersAfterDeactivation() {
    FeatureAdaptiveEntitySleep feature = new FeatureAdaptiveEntitySleep();
    EntityController controller = Mockito.mock(EntityController.class);
    Mockito.when(controller.getNearbyEntitySampler()).thenReturn(new NearbyEntitySampler());
    Sampler sampler = Mockito.mock(Sampler.class);
    Player player = Mockito.mock(Player.class);
    World world = Mockito.mock(World.class);
    Mockito.when(world.getUID()).thenReturn(UUID.randomUUID());
    Mockito.when(player.getWorld()).thenReturn(world);
    Mockito.when(player.getUniqueId()).thenReturn(UUID.randomUUID());
    Mockito.when(player.getBoundingBox()).thenAnswer(ignored -> new BoundingBox(0D, 64D, 0D, 1D, 66D, 1D));
    List<Runnable> regionTasks = new ArrayList<>();
    Mockito.when(controller.getFoliaPlayers()).thenReturn(new Player[]{player});
    Mockito.when(sampler.sample()).thenReturn(50D);

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class);
         MockedStatic<J> scheduling = Mockito.mockStatic(J.class);
         MockedStatic<LayMonitorEntity> managed = Mockito.mockStatic(LayMonitorEntity.class)) {
      laymonitor.when(() -> LayMonitor.controller(SampleController.class)).thenReturn(samples(sampler));
      laymonitor.when(() -> LayMonitor.controller(EntityController.class)).thenReturn(controller);
      scheduling.when(J::isFoliaThreading).thenReturn(true);
      scheduling.when(() -> J.runEntity(
          Mockito.eq(player),
          Mockito.any(Runnable.class),
          Mockito.eq(0),
          Mockito.any(Runnable.class)
      ))
          .thenAnswer(invocation -> {
            regionTasks.add(invocation.getArgument(1));
            return true;
          });

      feature.onActivate();
      feature.onTick();
      Assertions.assertEquals(1, regionTasks.size());
      feature.onDeactivate();
      Mockito.clearInvocations(player);

      regionTasks.getFirst().run();

      Mockito.verifyNoInteractions(player);
      managed.verify(() -> LayMonitorEntity.requestPause(
          Mockito.any(GameEntity.class),
          Mockito.eq(LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP)
      ), Mockito.never());
      managed.verify(() -> LayMonitorEntity.requestDoze(Mockito.any(GameEntity.class)), Mockito.never());
    }
  }

  @Test
  void delayedFoliaOwnersSuppressCyclesUntilEveryAnchorRetires() {
    FeatureAdaptiveEntitySleep feature = new FeatureAdaptiveEntitySleep();
    EntityController controller = Mockito.mock(EntityController.class);
    Mockito.when(controller.getNearbyEntitySampler()).thenReturn(new NearbyEntitySampler());
    Sampler sampler = Mockito.mock(Sampler.class);
    Player first = Mockito.mock(Player.class);
    Player second = Mockito.mock(Player.class);
    Mockito.when(controller.getFoliaPlayers()).thenReturn(new Player[]{first, second});
    Mockito.when(sampler.sample()).thenReturn(50D);
    List<Runnable> retired = new ArrayList<>();

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class);
         MockedStatic<J> scheduling = Mockito.mockStatic(J.class);
         MockedStatic<LayMonitorEntity> managed = Mockito.mockStatic(LayMonitorEntity.class)) {
      laymonitor.when(() -> LayMonitor.controller(SampleController.class)).thenReturn(samples(sampler));
      laymonitor.when(() -> LayMonitor.controller(EntityController.class)).thenReturn(controller);
      scheduling.when(J::isFoliaThreading).thenReturn(true);
      scheduling.when(() -> J.runEntity(
          Mockito.any(Player.class),
          Mockito.any(Runnable.class),
          Mockito.eq(0),
          Mockito.any(Runnable.class)
      )).thenAnswer(invocation -> {
        retired.add(invocation.getArgument(3));
        return true;
      });

      feature.onActivate();
      feature.onTick();
      feature.onTick();
      Assertions.assertEquals(2, retired.size());

      retired.getFirst().run();
      retired.getFirst().run();
      feature.onTick();
      Assertions.assertEquals(2, retired.size());

      retired.get(1).run();
      feature.onTick();
      Assertions.assertEquals(4, retired.size());
      feature.onDeactivate();
    }
  }

  @Test
  void rejectedAndRetiredAnchorReleasesFlightExactlyOnce() {
    FeatureAdaptiveEntitySleep feature = new FeatureAdaptiveEntitySleep();
    EntityController controller = Mockito.mock(EntityController.class);
    Mockito.when(controller.getNearbyEntitySampler()).thenReturn(new NearbyEntitySampler());
    Sampler sampler = Mockito.mock(Sampler.class);
    Player player = Mockito.mock(Player.class);
    World world = Mockito.mock(World.class);
    Mockito.when(world.getUID()).thenReturn(UUID.randomUUID());
    Mockito.when(player.getWorld()).thenReturn(world);
    Mockito.when(player.getUniqueId()).thenReturn(UUID.randomUUID());
    Mockito.when(player.getBoundingBox()).thenAnswer(ignored -> new BoundingBox(0D, 64D, 0D, 1D, 66D, 1D));
    Mockito.when(controller.getFoliaPlayers()).thenReturn(new Player[]{player});
    Mockito.when(sampler.sample()).thenReturn(50D);
    List<Runnable> retired = new ArrayList<>();

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class);
         MockedStatic<J> scheduling = Mockito.mockStatic(J.class);
         MockedStatic<LayMonitorEntity> managed = Mockito.mockStatic(LayMonitorEntity.class)) {
      laymonitor.when(() -> LayMonitor.controller(SampleController.class)).thenReturn(samples(sampler));
      laymonitor.when(() -> LayMonitor.controller(EntityController.class)).thenReturn(controller);
      scheduling.when(J::isFoliaThreading).thenReturn(true);
      scheduling.when(() -> J.runEntity(
          Mockito.eq(player),
          Mockito.any(Runnable.class),
          Mockito.eq(0),
          Mockito.any(Runnable.class)
      )).thenAnswer(invocation -> {
        Runnable retirement = invocation.getArgument(3);
        retired.add(retirement);
        retirement.run();
        retirement.run();
        return false;
      });

      feature.onActivate();
      feature.onTick();
      feature.onTick();

      Assertions.assertEquals(2, retired.size());
      feature.onDeactivate();
    }
  }

  @Test
  void staleFoliaEntityHandoffCannotMutateAfterDeactivation() {
    FeatureAdaptiveEntitySleep feature = new FeatureAdaptiveEntitySleep();
    EntityController controller = Mockito.mock(EntityController.class);
    Mockito.when(controller.getNearbyEntitySampler()).thenReturn(new NearbyEntitySampler());
    Sampler sampler = Mockito.mock(Sampler.class);
    Player player = Mockito.mock(Player.class);
    World world = Mockito.mock(World.class);
    Mockito.when(world.getUID()).thenReturn(UUID.randomUUID());
    Mockito.when(player.getWorld()).thenReturn(world);
    Mockito.when(player.getUniqueId()).thenReturn(UUID.randomUUID());
    Mockito.when(player.getBoundingBox()).thenAnswer(ignored -> new BoundingBox(0D, 64D, 0D, 1D, 66D, 1D));
    Entity entity = Mockito.mock(Entity.class);
    List<Entity> taskEntities = new ArrayList<>();
    List<Runnable> regionTasks = new ArrayList<>();
    Mockito.when(controller.getFoliaPlayers()).thenReturn(new Player[]{player});
    Mockito.when(sampler.sample()).thenReturn(50D);
    Mockito.when(player.isOnline()).thenReturn(true);
    Mockito.when(player.getNearbyEntities(Mockito.anyDouble(), Mockito.anyDouble(), Mockito.anyDouble()))
        .thenReturn(List.of(entity));

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class);
         MockedStatic<J> scheduling = Mockito.mockStatic(J.class);
         MockedStatic<LayMonitorEntity> managed = Mockito.mockStatic(LayMonitorEntity.class)) {
      laymonitor.when(() -> LayMonitor.controller(SampleController.class)).thenReturn(samples(sampler));
      laymonitor.when(() -> LayMonitor.controller(EntityController.class)).thenReturn(controller);
      scheduling.when(J::isFoliaThreading).thenReturn(true);
      scheduling.when(() -> J.isOwnedByCurrentRegion(Mockito.any(Entity.class)))
          .thenAnswer(invocation -> invocation.getArgument(0) == player);
      scheduling.when(() -> J.runEntity(
          Mockito.any(Entity.class),
          Mockito.any(Runnable.class),
          Mockito.eq(0),
          Mockito.any(Runnable.class)
      ))
          .thenAnswer(invocation -> {
            taskEntities.add(invocation.getArgument(0));
            regionTasks.add(invocation.getArgument(1));
            return true;
          });

      feature.onActivate();
      feature.onTick();
      Assertions.assertEquals(1, regionTasks.size());
      Assertions.assertSame(player, taskEntities.getFirst());
      regionTasks.getFirst().run();
      Assertions.assertEquals(2, regionTasks.size());
      Assertions.assertSame(entity, taskEntities.get(1));
      feature.onDeactivate();
      Mockito.clearInvocations(entity);

      regionTasks.get(1).run();

      Mockito.verifyNoInteractions(entity);
      managed.verify(() -> LayMonitorEntity.requestPause(
          Mockito.any(GameEntity.class),
          Mockito.eq(LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP)
      ), Mockito.never());
      managed.verify(() -> LayMonitorEntity.requestDoze(Mockito.any(GameEntity.class)), Mockito.never());
    }
  }

  @Test
  void crossRegionTargetWakeRunsOnlyOnTheTargetOwner() {
    FeatureAdaptiveEntitySleep feature = new FeatureAdaptiveEntitySleep();
    Entity source = Mockito.mock(Entity.class);
    Entity target = Mockito.mock(Entity.class);
    EntityTargetEvent event = Mockito.mock(EntityTargetEvent.class);
    List<Runnable> targetTasks = new ArrayList<>();
    Mockito.when(event.getEntity()).thenReturn(source);
    Mockito.when(event.getTarget()).thenReturn(target);
    Mockito.when(source.isDead()).thenReturn(true);
    Mockito.when(target.isDead()).thenReturn(false);
    Mockito.clearInvocations(target);

    try (MockedStatic<J> scheduling = Mockito.mockStatic(J.class);
         MockedStatic<LayMonitorEntity> managed = Mockito.mockStatic(LayMonitorEntity.class)) {
      scheduling.when(J::isFoliaThreading).thenReturn(true);
      scheduling.when(() -> J.isOwnedByCurrentRegion(source)).thenReturn(true);
      scheduling.when(() -> J.isOwnedByCurrentRegion(target)).thenReturn(false);
      scheduling.when(() -> J.runEntity(Mockito.eq(target), Mockito.any(Runnable.class)))
          .thenAnswer(invocation -> {
            targetTasks.add(invocation.getArgument(1));
            return true;
          });
      managed.when(() -> LayMonitorEntity.isPausedBy(new BukkitGameEntity(target), LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP))
          .thenReturn(true);

      feature.onActivate();
      feature.onTarget(
          event.getEntity() == null ? null : new BukkitGameEntity(event.getEntity()),
          event.getTarget() == null ? null : new BukkitGameEntity(event.getTarget())
      );

      Assertions.assertEquals(1, targetTasks.size());
      Mockito.verifyNoInteractions(target);
      targetTasks.getFirst().run();

      Mockito.verify(target).isDead();
      managed.verify(() -> LayMonitorEntity.releasePause(
          new BukkitGameEntity(target),
          LayMonitorEntity.PauseOwner.ADAPTIVE_ENTITY_SLEEP
      ));
      feature.onDeactivate();
    }
  }
}
