package art.arcane.laymonitor.api.protect;

import art.arcane.laymonitor.api.protect.internal.ProtectionInstaller;
import art.arcane.laymonitor.api.protect.internal.ProtectionRegistry;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

class LayMonitorProtectionTest {

  @AfterEach
  void uninstallEverything() {
    ProtectionInstaller.install(null);
  }

  private static Entity entity() {
    Map<NamespacedKey, Integer> integers = new HashMap<>();
    PersistentDataContainer container = Mockito.mock(PersistentDataContainer.class);
    Mockito.when(container.isEmpty()).thenAnswer(i -> integers.isEmpty());
    Mockito.when(container.getKeys()).thenAnswer(i -> new LinkedHashSet<>(integers.keySet()));
    Mockito.when(container.get(Mockito.any(NamespacedKey.class), Mockito.eq(PersistentDataType.INTEGER)))
        .thenAnswer(i -> integers.get(i.<NamespacedKey>getArgument(0)));
    Mockito.when(container.has(Mockito.any(NamespacedKey.class), Mockito.eq(PersistentDataType.INTEGER)))
        .thenAnswer(i -> integers.containsKey(i.<NamespacedKey>getArgument(0)));
    Mockito.doAnswer(i -> {
      integers.put(i.getArgument(0), i.getArgument(2));
      return null;
    }).when(container).set(Mockito.any(NamespacedKey.class), Mockito.eq(PersistentDataType.INTEGER), Mockito.anyInt());
    Mockito.doAnswer(i -> {
      integers.remove(i.<NamespacedKey>getArgument(0));
      return null;
    }).when(container).remove(Mockito.any(NamespacedKey.class));

    World world = Mockito.mock(World.class);
    Mockito.when(world.getName()).thenReturn("world");
    Entity entity = Mockito.mock(Entity.class);
    Mockito.when(entity.getUniqueId()).thenReturn(UUID.randomUUID());
    Mockito.when(entity.getType()).thenReturn(EntityType.WOLF);
    Mockito.when(entity.getWorld()).thenReturn(world);
    Mockito.when(entity.getScoreboardTags()).thenReturn(Set.of());
    Mockito.when(entity.getPersistentDataContainer()).thenReturn(container);
    return entity;
  }

  private static Plugin plugin(String name) {
    Plugin plugin = Mockito.mock(Plugin.class);
    Mockito.when(plugin.getName()).thenReturn(name);
    return plugin;
  }

  @Test
  void everyCallIsSafeAndInertWhenLayMonitorIsAbsent() {
    ProtectionInstaller.install(null);
    Entity wolf = entity();
    Plugin owner = plugin("GuardianPets");

    Assertions.assertFalse(LayMonitorProtection.available());
    Assertions.assertFalse(LayMonitorProtection.protect(wolf, owner, LayMonitorOperation.STACK));
    Assertions.assertFalse(LayMonitorProtection.protect(wolf, owner, LayMonitorOperations.all()));
    Assertions.assertFalse(LayMonitorProtection.release(wolf, owner));
    Assertions.assertFalse(LayMonitorProtection.invalidate(wolf));
    Assertions.assertFalse(LayMonitorProtection.isProtected(wolf, LayMonitorOperation.STACK));
    Assertions.assertEquals(LayMonitorOperations.NONE, LayMonitorProtection.operationsFor(wolf));
    Assertions.assertEquals("", LayMonitorProtection.ownerOf(wolf));
    Mockito.verify(wolf, Mockito.never()).getPersistentDataContainer();
  }

  @Test
  void aNullOwnerIsRefusedEvenWhenBound() {
    ProtectionInstaller.install(new ProtectionRegistry("laymonitor"));
    Entity wolf = entity();

    Assertions.assertTrue(LayMonitorProtection.available());
    Assertions.assertFalse(LayMonitorProtection.protect(wolf, null, LayMonitorOperation.STACK));
    Assertions.assertFalse(LayMonitorProtection.release(wolf, null));
  }

  @Test
  void protectAndReleaseRoundTripThroughTheBoundRegistry() {
    ProtectionInstaller.install(new ProtectionRegistry("laymonitor"));
    Entity wolf = entity();
    Plugin owner = plugin("GuardianPets");

    Assertions.assertTrue(LayMonitorProtection.protect(wolf, owner, LayMonitorOperation.STACK, LayMonitorOperation.SLEEP));
    Assertions.assertTrue(LayMonitorProtection.isProtected(wolf, LayMonitorOperation.STACK));
    Assertions.assertTrue(LayMonitorProtection.isProtected(wolf, LayMonitorOperation.SLEEP));
    Assertions.assertFalse(LayMonitorProtection.isProtected(wolf, LayMonitorOperation.PURGE));
    Assertions.assertEquals("guardianpets", LayMonitorProtection.ownerOf(wolf));

    Assertions.assertTrue(LayMonitorProtection.release(wolf, owner));
    Assertions.assertEquals(LayMonitorOperations.NONE, LayMonitorProtection.operationsFor(wolf));
  }

  @Test
  void ruleDeclarationsReachTheFacadeWithoutAnyClaimBeingWritten() {
    ProtectionRegistry registry = new ProtectionRegistry("laymonitor").withBuiltInRules(
        List.of(LayMonitorProtectionRule.of("wolves", LayMonitorOperation.TRIM).withEntityTypes(EntityType.WOLF)));
    ProtectionInstaller.install(registry);

    Assertions.assertTrue(LayMonitorProtection.isProtected(entity(), LayMonitorOperation.TRIM));
  }

  @Test
  void invalidateIsTheDocumentedEscapeHatchForStateWrittenOutsideTheApi() {
    ProtectionRegistry registry = new ProtectionRegistry("laymonitor").withBuiltInRules(
        List.of(LayMonitorProtectionRule.of("wolves", LayMonitorOperation.TRIM).withEntityTypes(EntityType.WOLF)));
    ProtectionInstaller.install(registry);
    Entity wolf = entity();

    Assertions.assertTrue(LayMonitorProtection.isProtected(wolf, LayMonitorOperation.TRIM));
    Assertions.assertEquals(1, registry.cache().size());
    Assertions.assertTrue(LayMonitorProtection.invalidate(wolf));
    Assertions.assertEquals(0, registry.cache().size());
  }

  @Test
  void uninstallOnlyClearsTheMatchingRegistry() {
    ProtectionRegistry first = new ProtectionRegistry("laymonitor");
    ProtectionRegistry second = new ProtectionRegistry("laymonitor");

    ProtectionInstaller.install(first);
    ProtectionInstaller.uninstall(second);
    Assertions.assertSame(first, ProtectionInstaller.binding());

    ProtectionInstaller.uninstall(first);
    Assertions.assertNull(ProtectionInstaller.binding());
  }
}
