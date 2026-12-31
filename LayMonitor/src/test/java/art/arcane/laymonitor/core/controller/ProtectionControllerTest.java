package art.arcane.laymonitor.core.controller;

import art.arcane.laymonitor.api.protect.LayMonitorOperation;
import art.arcane.laymonitor.api.protect.LayMonitorOperations;
import art.arcane.laymonitor.api.protect.LayMonitorProtectionRule;
import art.arcane.laymonitor.api.protect.internal.ProtectionDeclaration;
import art.arcane.laymonitor.api.protect.internal.ProtectionRuleSet;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EntityType;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

class ProtectionControllerTest {

  private static ProtectionRuleSet builtIns() {
    return ProtectionRuleSet.compile(List.of(
        new ProtectionDeclaration("laymonitor", "LayMonitor", ProtectionController.builtInRules())));
  }

  @Test
  void laymonitorShipsTheLegacyNoStackBridgeRule() {
    List<LayMonitorProtectionRule> rules = ProtectionController.builtInRules();

    Assertions.assertEquals(1, rules.size());
    Assertions.assertEquals(ProtectionController.LEGACY_RULE_ID, rules.getFirst().ruleId());
    Assertions.assertEquals(
        Set.of(ProtectionController.LEGACY_NO_STACK_KEY),
        rules.getFirst().markerKeys());
  }

  @Test
  void theLegacyKeyIsTheExactVolmLibStackExclusionKeySoAdaptKeepsWorking() {
    Assertions.assertEquals(new NamespacedKey("volmit", "no-stack"), ProtectionController.LEGACY_NO_STACK_KEY);
    Assertions.assertEquals("volmit", ProtectionController.LEGACY_NO_STACK_KEY.getNamespace());
    Assertions.assertEquals("no-stack", ProtectionController.LEGACY_NO_STACK_KEY.getKey());
  }

  @Test
  void theLegacyMarkerCoversEveryGateThatConsultedStackExclusionPlusSleep() {
    int mask = builtIns().entityMask(
        EntityType.ZOMBIE, "world", ProtectionController.LEGACY_NO_STACK_KEY::equals, tag -> false);

    Assertions.assertTrue(LayMonitorOperations.covers(mask, LayMonitorOperation.STACK));
    Assertions.assertTrue(LayMonitorOperations.covers(mask, LayMonitorOperation.TRIM));
    Assertions.assertTrue(LayMonitorOperations.covers(mask, LayMonitorOperation.PURGE));
    Assertions.assertTrue(LayMonitorOperations.covers(mask, LayMonitorOperation.DESPAWN));
    Assertions.assertTrue(LayMonitorOperations.covers(mask, LayMonitorOperation.SLEEP));
  }

  @Test
  void theLegacyMarkerDoesNotGrantSpawnCap() {
    int mask = builtIns().entityMask(
        EntityType.ZOMBIE, "world", ProtectionController.LEGACY_NO_STACK_KEY::equals, tag -> false);

    Assertions.assertFalse(LayMonitorOperations.covers(mask, LayMonitorOperation.SPAWN_CAP));
  }

  @Test
  void anUnmarkedEntityGetsNothingFromTheBuiltInRules() {
    Assertions.assertEquals(LayMonitorOperations.NONE,
        builtIns().entityMask(EntityType.ZOMBIE, "world", key -> false, tag -> false));
  }

  @Test
  void theBuiltInRulesNeverGateSpawnsBecauseTheyDependOnEntityState() {
    Assertions.assertEquals(LayMonitorOperations.NONE,
        builtIns().spawnMask(EntityType.ZOMBIE, "world", CreatureSpawnEvent.SpawnReason.CUSTOM));
  }
}
