package art.arcane.laymonitor.api.protect.internal;

import art.arcane.laymonitor.api.protect.LayMonitorOperation;
import art.arcane.laymonitor.api.protect.LayMonitorOperations;
import art.arcane.laymonitor.api.protect.LayMonitorProtectionRule;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EntityType;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

class ProtectionRuleSetTest {
  private static final NamespacedKey PET = new NamespacedKey("example", "pet");
  private static final NamespacedKey OTHER = new NamespacedKey("example", "other");
  private static final Predicate<NamespacedKey> NO_MARKER = key -> false;
  private static final Predicate<String> NO_TAG = tag -> false;

  private static ProtectionRuleSet compile(LayMonitorProtectionRule... rules) {
    return ProtectionRuleSet.compile(List.of(new ProtectionDeclaration("example", "Example", List.of(rules))));
  }

  @Test
  void emptyRuleSetProtectsNothing() {
    ProtectionRuleSet set = ProtectionRuleSet.compile(List.of());
    Assertions.assertTrue(set.isEmpty());
    Assertions.assertEquals(LayMonitorOperations.NONE,
        set.entityMask(EntityType.WOLF, "world", key -> true, tag -> true));
  }

  @Test
  void unconstrainedRuleMatchesEveryEntity() {
    ProtectionRuleSet set = compile(LayMonitorProtectionRule.of("all", LayMonitorOperation.TRIM));
    Assertions.assertTrue(LayMonitorOperations.covers(
        set.entityMask(EntityType.ZOMBIE, "nether", NO_MARKER, NO_TAG), LayMonitorOperation.TRIM));
  }

  @Test
  void entityTypeFilterExcludesOtherTypes() {
    ProtectionRuleSet set = compile(
        LayMonitorProtectionRule.of("wolves", LayMonitorOperation.STACK).withEntityTypes(EntityType.WOLF));
    Assertions.assertTrue(LayMonitorOperations.covers(
        set.entityMask(EntityType.WOLF, "world", NO_MARKER, NO_TAG), LayMonitorOperation.STACK));
    Assertions.assertFalse(LayMonitorOperations.covers(
        set.entityMask(EntityType.ZOMBIE, "world", NO_MARKER, NO_TAG), LayMonitorOperation.STACK));
  }

  @Test
  void worldFilterIsCaseInsensitiveAndExcludesOtherWorlds() {
    ProtectionRuleSet set = compile(
        LayMonitorProtectionRule.of("arena", LayMonitorOperation.PURGE).withWorlds("Arena"));
    Assertions.assertTrue(LayMonitorOperations.covers(
        set.entityMask(EntityType.ZOMBIE, "arena", NO_MARKER, NO_TAG), LayMonitorOperation.PURGE));
    Assertions.assertTrue(LayMonitorOperations.covers(
        set.entityMask(EntityType.ZOMBIE, "ARENA", NO_MARKER, NO_TAG), LayMonitorOperation.PURGE));
    Assertions.assertFalse(LayMonitorOperations.covers(
        set.entityMask(EntityType.ZOMBIE, "world", NO_MARKER, NO_TAG), LayMonitorOperation.PURGE));
  }

  @Test
  void markerKeysMatchWhenAnyKeyIsPresent() {
    ProtectionRuleSet set = compile(
        LayMonitorProtectionRule.of("pets", LayMonitorOperation.SLEEP).withMarkerKeys(PET, OTHER));
    Assertions.assertTrue(set.isMarkerSensitive());
    Assertions.assertTrue(LayMonitorOperations.covers(
        set.entityMask(EntityType.WOLF, "world", key -> OTHER.equals(key), NO_TAG), LayMonitorOperation.SLEEP));
    Assertions.assertFalse(LayMonitorOperations.covers(
        set.entityMask(EntityType.WOLF, "world", NO_MARKER, NO_TAG), LayMonitorOperation.SLEEP));
  }

  @Test
  void scoreboardTagsMatchWhenAnyTagIsPresent() {
    ProtectionRuleSet set = compile(
        LayMonitorProtectionRule.of("tagged", LayMonitorOperation.DESPAWN).withScoreboardTags("quest", "boss"));
    Assertions.assertTrue(set.isTagSensitive());
    Assertions.assertTrue(LayMonitorOperations.covers(
        set.entityMask(EntityType.ZOMBIE, "world", NO_MARKER, "boss"::equals), LayMonitorOperation.DESPAWN));
    Assertions.assertFalse(LayMonitorOperations.covers(
        set.entityMask(EntityType.ZOMBIE, "world", NO_MARKER, "loot"::equals), LayMonitorOperation.DESPAWN));
  }

  @Test
  void facetsAreAndedTogether() {
    ProtectionRuleSet set = compile(LayMonitorProtectionRule.of("narrow", LayMonitorOperation.TRIM)
        .withEntityTypes(EntityType.WOLF)
        .withWorlds("world")
        .withMarkerKeys(PET));

    Assertions.assertTrue(LayMonitorOperations.covers(
        set.entityMask(EntityType.WOLF, "world", PET::equals, NO_TAG), LayMonitorOperation.TRIM));
    Assertions.assertFalse(LayMonitorOperations.covers(
        set.entityMask(EntityType.WOLF, "nether", PET::equals, NO_TAG), LayMonitorOperation.TRIM));
    Assertions.assertFalse(LayMonitorOperations.covers(
        set.entityMask(EntityType.CAT, "world", PET::equals, NO_TAG), LayMonitorOperation.TRIM));
    Assertions.assertFalse(LayMonitorOperations.covers(
        set.entityMask(EntityType.WOLF, "world", NO_MARKER, NO_TAG), LayMonitorOperation.TRIM));
  }

  @Test
  void operationsFromSeveralMatchingRulesAreUnioned() {
    ProtectionRuleSet set = compile(
        LayMonitorProtectionRule.of("a", LayMonitorOperation.STACK),
        LayMonitorProtectionRule.of("b", LayMonitorOperation.SLEEP));
    int mask = set.entityMask(EntityType.WOLF, "world", NO_MARKER, NO_TAG);
    Assertions.assertEquals(LayMonitorOperations.of(LayMonitorOperation.STACK, LayMonitorOperation.SLEEP), mask);
  }

  @Test
  void spawnMaskHonoursSpawnReasons() {
    ProtectionRuleSet set = compile(LayMonitorProtectionRule.of("summons", LayMonitorOperation.SPAWN_CAP)
        .withEntityTypes(EntityType.WOLF)
        .withSpawnReasons(CreatureSpawnEvent.SpawnReason.CUSTOM));

    Assertions.assertTrue(set.isSpawnSensitive());
    Assertions.assertTrue(LayMonitorOperations.covers(
        set.spawnMask(EntityType.WOLF, "world", CreatureSpawnEvent.SpawnReason.CUSTOM),
        LayMonitorOperation.SPAWN_CAP));
    Assertions.assertFalse(LayMonitorOperations.covers(
        set.spawnMask(EntityType.WOLF, "world", CreatureSpawnEvent.SpawnReason.NATURAL),
        LayMonitorOperation.SPAWN_CAP));
    Assertions.assertFalse(LayMonitorOperations.covers(
        set.spawnMask(EntityType.WOLF, "world", null),
        LayMonitorOperation.SPAWN_CAP));
  }

  @Test
  void spawnMaskAppliesReasonFreeRulesWithoutAReason() {
    ProtectionRuleSet set = compile(LayMonitorProtectionRule.of("summons", LayMonitorOperation.SPAWN_CAP)
        .withEntityTypes(EntityType.ARMOR_STAND));
    Assertions.assertTrue(LayMonitorOperations.covers(
        set.spawnMask(EntityType.ARMOR_STAND, "world", null), LayMonitorOperation.SPAWN_CAP));
  }

  @Test
  void spawnMaskIgnoresRulesThatDependOnEntityState() {
    ProtectionRuleSet set = compile(LayMonitorProtectionRule.of("marked", LayMonitorOperation.SPAWN_CAP)
        .withMarkerKeys(PET));
    Assertions.assertEquals(LayMonitorOperations.NONE,
        set.spawnMask(EntityType.WOLF, "world", CreatureSpawnEvent.SpawnReason.CUSTOM));
  }

  @Test
  void entityMaskIgnoresSpawnReasonsBecauseTheyAreUnknowableAfterSpawn() {
    ProtectionRuleSet set = compile(LayMonitorProtectionRule.of("summons", LayMonitorOperation.SPAWN_CAP)
        .withSpawnReasons(CreatureSpawnEvent.SpawnReason.CUSTOM));
    Assertions.assertTrue(LayMonitorOperations.covers(
        set.entityMask(EntityType.WOLF, "world", NO_MARKER, NO_TAG), LayMonitorOperation.SPAWN_CAP));
  }

  @Test
  void rulesWithNoOperationsAreDropped() {
    ProtectionRuleSet set = compile(LayMonitorProtectionRule.of("empty", LayMonitorOperations.NONE));
    Assertions.assertTrue(set.isEmpty());
  }

  @Test
  void rulesWithBlankIdsAreDropped() {
    ProtectionRuleSet set = compile(LayMonitorProtectionRule.of("   ", LayMonitorOperation.TRIM));
    Assertions.assertTrue(set.isEmpty());
  }

  @Test
  void duplicateRuleIdsFromOneProviderAreDeduplicated() {
    ProtectionRuleSet set = compile(
        LayMonitorProtectionRule.of("same", LayMonitorOperation.TRIM),
        LayMonitorProtectionRule.of("same", LayMonitorOperation.PURGE));
    Assertions.assertEquals(1, set.size());
    Assertions.assertFalse(LayMonitorOperations.covers(
        set.entityMask(EntityType.ZOMBIE, "world", NO_MARKER, NO_TAG), LayMonitorOperation.PURGE));
  }

  @Test
  void sameRuleIdFromDifferentProvidersIsKept() {
    ProtectionRuleSet set = ProtectionRuleSet.compile(List.of(
        new ProtectionDeclaration("a", "A", List.of(LayMonitorProtectionRule.of("same", LayMonitorOperation.TRIM))),
        new ProtectionDeclaration("b", "B", List.of(LayMonitorProtectionRule.of("same", LayMonitorOperation.PURGE)))));
    Assertions.assertEquals(2, set.size());
  }

  @Test
  void ruleIdsAreStrippedOfControlCharacters() {
    ProtectionRuleSet set = compile(LayMonitorProtectionRule.of("bad\u0007id\n", LayMonitorOperation.TRIM));
    Assertions.assertEquals(List.of("example/badid"), set.ruleIds());
  }

  @Test
  void identicalDeclarationsCompileToEqualRuleSets() {
    ProtectionRuleSet first = compile(LayMonitorProtectionRule.of("pets", LayMonitorOperation.STACK).withMarkerKeys(PET));
    ProtectionRuleSet second = compile(LayMonitorProtectionRule.of("pets", LayMonitorOperation.STACK).withMarkerKeys(PET));
    Assertions.assertEquals(first, second);
  }

  @Test
  void differentDeclarationsCompileToDifferentRuleSets() {
    ProtectionRuleSet first = compile(LayMonitorProtectionRule.of("pets", LayMonitorOperation.STACK));
    ProtectionRuleSet second = compile(LayMonitorProtectionRule.of("pets", LayMonitorOperation.TRIM));
    Assertions.assertNotEquals(first, second);
  }

  @Test
  void declaredOperationsIsTheUnionAcrossRules() {
    ProtectionRuleSet set = compile(
        LayMonitorProtectionRule.of("a", LayMonitorOperation.STACK),
        LayMonitorProtectionRule.of("b", LayMonitorOperation.SPAWN_CAP));
    Assertions.assertEquals(
        LayMonitorOperations.of(LayMonitorOperation.STACK, LayMonitorOperation.SPAWN_CAP),
        set.declaredOperations());
  }

  @Test
  void nullSetsInARuleAreTreatedAsUnconstrained() {
    LayMonitorProtectionRule rule = new LayMonitorProtectionRule("lenient",
        LayMonitorOperations.of(LayMonitorOperation.TRIM), null, null, null, null, null);
    Assertions.assertEquals(Set.of(), rule.entityTypes());
    ProtectionRuleSet set = compile(rule);
    Assertions.assertTrue(LayMonitorOperations.covers(
        set.entityMask(EntityType.BAT, "anything", NO_MARKER, NO_TAG), LayMonitorOperation.TRIM));
  }
}
