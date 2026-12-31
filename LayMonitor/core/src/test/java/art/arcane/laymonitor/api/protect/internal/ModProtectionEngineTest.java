package art.arcane.laymonitor.api.protect.internal;

import art.arcane.laymonitor.api.protect.LayMonitorModProtection;
import art.arcane.laymonitor.api.protect.LayMonitorModProtectionProvider;
import art.arcane.laymonitor.api.protect.LayMonitorModProtectionRule;
import art.arcane.laymonitor.api.protect.LayMonitorOperation;
import art.arcane.laymonitor.api.protect.LayMonitorOperations;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModProtectionEngineTest {
  private final List<String> log = new ArrayList<>();
  private final ModProtectionEngine engine = new ModProtectionEngine(new FakeEntities(), log::add);

  @AfterEach
  void uninstall() {
    engine.uninstall();
  }

  @Test
  void claimsPersistAsTagsAndMergePerOwner() {
    FakeEntity pet = new FakeEntity("minecraft:wolf", "world");

    assertTrue(engine.protect(pet, "PetMod", LayMonitorOperations.of(LayMonitorOperation.TRIM)));
    assertTrue(engine.protect(pet, "PetMod", LayMonitorOperations.of(LayMonitorOperation.STACK)));
    assertTrue(engine.protect(pet, "guards", LayMonitorOperations.of(LayMonitorOperation.PURGE)));

    assertEquals(2, pet.tags.size());
    assertTrue(engine.isProtected(pet, LayMonitorOperation.TRIM));
    assertTrue(engine.isProtected(pet, LayMonitorOperation.STACK));
    assertTrue(engine.isProtected(pet, LayMonitorOperation.PURGE));
    assertFalse(engine.isProtected(pet, LayMonitorOperation.SLEEP));
    assertEquals("guards,petmod", engine.ownerOf(pet));

    assertTrue(engine.release(pet, "PetMod"));
    assertFalse(engine.isProtected(pet, LayMonitorOperation.TRIM));
    assertEquals("guards", engine.ownerOf(pet));
  }

  @Test
  void rulesMatchTypeWorldTagsAndMarkers() {
    LayMonitorModProtectionProvider provider = () -> List.of(
        LayMonitorModProtectionRule.of("villagers", LayMonitorOperation.TRIM).withEntityTypes("villager").withWorlds("World"),
        LayMonitorModProtectionRule.of("tagged", LayMonitorOperation.PURGE).withScoreboardTags("keep"),
        LayMonitorModProtectionRule.of("marked", LayMonitorOperation.SLEEP).withMarkerKeys("petmod:pet"));
    engine.reconcile(List.of(new ModProtectionEngine.Provider(provider, "petmod")));

    FakeEntity villager = new FakeEntity("minecraft:villager", "world");
    FakeEntity elsewhere = new FakeEntity("minecraft:villager", "world_nether");
    FakeEntity tagged = new FakeEntity("minecraft:zombie", "world");
    tagged.tags.add("keep");
    tagged.tags.add("petmod:pet");

    assertTrue(engine.isProtected(villager, LayMonitorOperation.TRIM));
    assertFalse(engine.isProtected(elsewhere, LayMonitorOperation.TRIM));
    assertEquals(LayMonitorOperations.of(LayMonitorOperation.PURGE, LayMonitorOperation.SLEEP), engine.operationsFor(tagged));
  }

  @Test
  void spawnCapRulesHonourSpawnReasons() {
    LayMonitorModProtectionProvider provider = () -> List.of(
        LayMonitorModProtectionRule.of("spawners", LayMonitorOperation.SPAWN_CAP).withSpawnReasons("spawner"));
    engine.reconcile(List.of(new ModProtectionEngine.Provider(provider, "petmod")));

    assertTrue(engine.spawnProtected("minecraft:zombie", "world", "SPAWNER"));
    assertFalse(engine.spawnProtected("minecraft:zombie", "world", "NATURAL"));
  }

  @Test
  void failingProviderKeepsItsLastGoodRules() {
    boolean[] fail = {false};
    LayMonitorModProtectionProvider provider = new LayMonitorModProtectionProvider() {
      @Override
      public List<LayMonitorModProtectionRule> rules() {
        if (fail[0]) {
          throw new IllegalStateException("boom");
        }
        return List.of(LayMonitorModProtectionRule.of("all", LayMonitorOperation.TRIM));
      }

      @Override
      public String providerId() {
        return "petmod-rules";
      }
    };
    List<ModProtectionEngine.Provider> providers = List.of(new ModProtectionEngine.Provider(provider, "petmod"));
    engine.reconcile(providers);
    fail[0] = true;

    assertEquals(1, engine.reconcile(providers));
    assertEquals(1, log.size());
    assertTrue(engine.isProtected(new FakeEntity("minecraft:cow", "world"), LayMonitorOperation.TRIM));
  }

  @Test
  void facadeAnswersOnlyWhileInstalled() {
    FakeEntity pet = new FakeEntity("minecraft:cat", "world");

    assertFalse(LayMonitorModProtection.available());
    assertFalse(LayMonitorModProtection.protect(pet, "petmod", LayMonitorOperation.TRIM));

    engine.install();

    assertTrue(LayMonitorModProtection.protect(pet, "petmod", LayMonitorOperation.TRIM));
    assertTrue(LayMonitorModProtection.isProtected(pet, LayMonitorOperation.TRIM));
    assertFalse(LayMonitorModProtection.isProtected("not an entity", LayMonitorOperation.TRIM));
  }

  private static final class FakeEntity {
    private final String type;
    private final String world;
    private final Set<String> tags = new LinkedHashSet<>();

    private FakeEntity(String type, String world) {
      this.type = type;
      this.world = world;
    }
  }

  private static final class FakeEntities implements ProtectionEntities {
    @Override
    public boolean isEntity(Object entity) {
      return entity instanceof FakeEntity;
    }

    @Override
    public String typeId(Object entity) {
      return ((FakeEntity) entity).type;
    }

    @Override
    public String worldName(Object entity) {
      return ((FakeEntity) entity).world;
    }

    @Override
    public Set<String> tags(Object entity) {
      return ((FakeEntity) entity).tags;
    }

    @Override
    public boolean addTag(Object entity, String tag) {
      return ((FakeEntity) entity).tags.add(tag);
    }

    @Override
    public boolean removeTag(Object entity, String tag) {
      return ((FakeEntity) entity).tags.remove(tag);
    }
  }
}
