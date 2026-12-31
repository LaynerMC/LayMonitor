package art.arcane.laymonitor.content.tweak;

import art.arcane.laymonitor.platform.bukkit.BukkitGameEntity;
import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.protect.LayMonitorOperation;
import art.arcane.laymonitor.api.protect.LayMonitorOperations;
import art.arcane.laymonitor.api.protect.internal.ProtectionBinding;
import art.arcane.laymonitor.api.protect.internal.ProtectionInstaller;
import art.arcane.laymonitor.model.LayMonitorEntity;
import art.arcane.laymonitor.util.common.scheduling.J;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Monster;
import org.bukkit.event.entity.EntityDamageEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import art.arcane.laymonitor.platform.LayMonitorPlatforms;
import art.arcane.laymonitor.platform.bukkit.BukkitEntityEventHost;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

class ProtectedEntityGateTest {

  // LayMonitorEntity's clinit builds NamespacedKeys from LayMonitor.instance; install a mock before any
  // test here touches LayMonitorEntity so this class does not depend on execution order
  static {
    if (LayMonitor.instance == null) {
      LayMonitor laymonitor = Mockito.mock(LayMonitor.class);
      Mockito.when(laymonitor.getName()).thenReturn("laymonitor");
      Mockito.when(laymonitor.namespace()).thenReturn("laymonitor");
      LayMonitor.instance = laymonitor;
    }
  }

  @AfterEach
  void unbind() {
    ProtectionInstaller.install(null);
  }

  private static void bindProtecting(int mask) {
    ProtectionInstaller.install(new ProtectionBinding() {
      @Override
      public int operationsFor(Entity entity) {
        return mask;
      }

      @Override
      public boolean isProtected(Entity entity, LayMonitorOperation operation) {
        return LayMonitorOperations.covers(mask, operation);
      }

      @Override
      public String ownerOf(Entity entity) {
        return "test";
      }

      @Override
      public boolean protect(Entity entity, String ownerName, int operations) {
        return false;
      }

      @Override
      public boolean release(Entity entity, String ownerName) {
        return false;
      }

      @Override
      public boolean invalidate(Entity entity) {
        return false;
      }

      @Override
      public boolean spawnProtected(EntityType type, String worldName,
                                    org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason reason) {
        return false;
      }

      @Override
      public boolean guardAllows(Entity entity, LayMonitorOperation operation) {
        return true;
      }

      @Override
      public int hydrate(Entity entity) {
        return mask;
      }

      @Override
      public int sweep(long nowMs, long retentionMs) {
        return 0;
      }
    });
  }

  @Test
  void fastIncinerationSkipsAnEntityProtectedFromDespawn() {
    bindProtecting(LayMonitorOperations.of(LayMonitorOperation.DESPAWN));
    TweakFastEntityIncineration tweak = new TweakFastEntityIncineration();
    EntityDamageEvent event = Mockito.mock(EntityDamageEvent.class);
    Monster monster = Mockito.mock(Monster.class);
    Location location = Mockito.mock(Location.class);
    Mockito.when(event.getCause()).thenReturn(EntityDamageEvent.DamageCause.FIRE_TICK);
    Mockito.when(event.getEntity()).thenReturn(monster);
    Mockito.when(monster.getLocation()).thenReturn(location);

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class);
         MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      laymonitor.when(() -> LayMonitor.hasNearbyPlayer(location, 32D)).thenReturn(false);

      BukkitEntityEventHost host = (BukkitEntityEventHost) LayMonitorPlatforms.get().entityEventHost().orElseThrow();
      tweak.onActivate();
      try {
        host.on(event);
      } finally {
        tweak.onDeactivate();
      }

      scheduling.verifyNoInteractions();
      laymonitor.verify(() -> LayMonitor.hasNearbyPlayer(Mockito.any(Location.class), Mockito.anyDouble()),
          Mockito.never());
    }
  }

  @Test
  void fastIncinerationStillFiresForAnEntityProtectedFromSomethingElse() {
    bindProtecting(LayMonitorOperations.of(LayMonitorOperation.STACK));
    TweakFastEntityIncineration tweak = new TweakFastEntityIncineration();
    EntityDamageEvent event = Mockito.mock(EntityDamageEvent.class);
    Monster monster = Mockito.mock(Monster.class);
    Location location = Mockito.mock(Location.class);
    Mockito.when(event.getCause()).thenReturn(EntityDamageEvent.DamageCause.FIRE_TICK);
    Mockito.when(event.getEntity()).thenReturn(monster);
    Mockito.when(monster.getLocation()).thenReturn(location);

    try (MockedStatic<LayMonitor> laymonitor = Mockito.mockStatic(LayMonitor.class);
         MockedStatic<J> scheduling = Mockito.mockStatic(J.class)) {
      laymonitor.when(() -> LayMonitor.hasNearbyPlayer(location, 32D)).thenReturn(false);
      scheduling.when(() -> J.runEntity(Mockito.eq(monster), Mockito.any(Runnable.class), Mockito.anyInt()))
          .thenReturn(true);

      BukkitEntityEventHost host = (BukkitEntityEventHost) LayMonitorPlatforms.get().entityEventHost().orElseThrow();
      tweak.onActivate();
      try {
        host.on(event);
      } finally {
        tweak.onDeactivate();
      }

      scheduling.verify(() -> J.runEntity(Mockito.eq(monster), Mockito.any(Runnable.class), Mockito.anyInt()));
    }
  }

  @Test
  void crowdPreventionSkipsAnEntityProtectedFromPurge() {
    bindProtecting(LayMonitorOperations.of(LayMonitorOperation.PURGE));
    TweakEntityCrowdPrevention tweak = new TweakEntityCrowdPrevention();
    Entity cow = Mockito.mock(Entity.class);

    try (MockedStatic<LayMonitorEntity> entities = Mockito.mockStatic(LayMonitorEntity.class)) {
      tweak.onCrowdCheck(new BukkitGameEntity(cow));

      entities.verify(() -> LayMonitorEntity.getCrowding(new BukkitGameEntity(cow)), Mockito.never());
    }
  }

  @Test
  void crowdPreventionSkipsPlayerNamedEntityByDefault() {
    bindProtecting(LayMonitorOperations.NONE);
    TweakEntityCrowdPrevention tweak = new TweakEntityCrowdPrevention();
    Entity cow = Mockito.mock(Entity.class);
    Mockito.when(cow.getCustomName()).thenReturn("Betsy");

    try (MockedStatic<LayMonitorEntity> entities = Mockito.mockStatic(LayMonitorEntity.class)) {
      tweak.onCrowdCheck(new BukkitGameEntity(cow));

      entities.verify(() -> LayMonitorEntity.getCrowding(new BukkitGameEntity(cow)), Mockito.never());
    }
  }

  @Test
  void crowdPreventionStillRunsForAnUnprotectedEntity() {
    bindProtecting(LayMonitorOperations.NONE);
    TweakEntityCrowdPrevention tweak = new TweakEntityCrowdPrevention();
    Entity cow = Mockito.mock(Entity.class);

    try (MockedStatic<LayMonitorEntity> entities = Mockito.mockStatic(LayMonitorEntity.class)) {
      entities.when(() -> LayMonitorEntity.getCrowding(new BukkitGameEntity(cow))).thenReturn(1D);

      tweak.onCrowdCheck(new BukkitGameEntity(cow));

      entities.verify(() -> LayMonitorEntity.getCrowding(new BukkitGameEntity(cow)));
    }
  }

  @Test
  void bubblerSkipsAnEntityProtectedFromDespawn() {
    bindProtecting(LayMonitorOperations.of(LayMonitorOperation.DESPAWN));
    TweakEntityBubbler tweak = new TweakEntityBubbler();
    Entity fish = Mockito.mock(Entity.class);

    tweak.onCrowdCheck(new BukkitGameEntity(fish));

    Mockito.verify(fish, Mockito.never()).getLocation();
  }

  @Test
  void gatesFallOpenWhenLayMonitorProtectionIsUnbound() {
    ProtectionInstaller.install(null);
    TweakEntityCrowdPrevention tweak = new TweakEntityCrowdPrevention();
    Entity cow = Mockito.mock(Entity.class);

    try (MockedStatic<LayMonitorEntity> entities = Mockito.mockStatic(LayMonitorEntity.class)) {
      entities.when(() -> LayMonitorEntity.getCrowding(new BukkitGameEntity(cow))).thenReturn(1D);

      tweak.onCrowdCheck(new BukkitGameEntity(cow));

      entities.verify(() -> LayMonitorEntity.getCrowding(new BukkitGameEntity(cow)));
    }
  }
}
