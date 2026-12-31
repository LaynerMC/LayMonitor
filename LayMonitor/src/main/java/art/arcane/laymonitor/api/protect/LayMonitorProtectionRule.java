package art.arcane.laymonitor.api.protect;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.EntityType;
import org.bukkit.event.entity.CreatureSpawnEvent;

import java.util.Objects;
import java.util.Set;

public record LayMonitorProtectionRule(String ruleId, int operations, Set<EntityType> entityTypes,
                                  Set<NamespacedKey> markerKeys, Set<String> scoreboardTags,
                                  Set<String> worldNames,
                                  Set<CreatureSpawnEvent.SpawnReason> spawnReasons) {
  public LayMonitorProtectionRule {
    Objects.requireNonNull(ruleId, "ruleId");
    operations = LayMonitorOperations.sanitize(operations);
    entityTypes = entityTypes == null ? Set.of() : Set.copyOf(entityTypes);
    markerKeys = markerKeys == null ? Set.of() : Set.copyOf(markerKeys);
    scoreboardTags = scoreboardTags == null ? Set.of() : Set.copyOf(scoreboardTags);
    worldNames = worldNames == null ? Set.of() : Set.copyOf(worldNames);
    spawnReasons = spawnReasons == null ? Set.of() : Set.copyOf(spawnReasons);
  }

  public static LayMonitorProtectionRule of(String ruleId, int operations) {
    return new LayMonitorProtectionRule(ruleId, operations, Set.of(), Set.of(), Set.of(), Set.of(), Set.of());
  }

  public static LayMonitorProtectionRule of(String ruleId, LayMonitorOperation... operations) {
    return of(ruleId, LayMonitorOperations.of(operations));
  }

  public LayMonitorProtectionRule withEntityTypes(EntityType... types) {
    return new LayMonitorProtectionRule(ruleId, operations, Set.of(types), markerKeys, scoreboardTags,
        worldNames, spawnReasons);
  }

  public LayMonitorProtectionRule withMarkerKeys(NamespacedKey... keys) {
    return new LayMonitorProtectionRule(ruleId, operations, entityTypes, Set.of(keys), scoreboardTags,
        worldNames, spawnReasons);
  }

  public LayMonitorProtectionRule withScoreboardTags(String... tags) {
    return new LayMonitorProtectionRule(ruleId, operations, entityTypes, markerKeys, Set.of(tags),
        worldNames, spawnReasons);
  }

  public LayMonitorProtectionRule withWorlds(String... worlds) {
    return new LayMonitorProtectionRule(ruleId, operations, entityTypes, markerKeys, scoreboardTags,
        Set.of(worlds), spawnReasons);
  }

  public LayMonitorProtectionRule withSpawnReasons(CreatureSpawnEvent.SpawnReason... reasons) {
    return new LayMonitorProtectionRule(ruleId, operations, entityTypes, markerKeys, scoreboardTags,
        worldNames, Set.of(reasons));
  }
}
