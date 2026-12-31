package art.arcane.laymonitor.api.protect;

import java.util.Objects;
import java.util.Set;

/**
 * A standing protection rule from a mod, the counterpart of a Bukkit plugin's {@code LayMonitorProtectionRule}. Entity
 * types are registry ids such as {@code minecraft:villager}; marker keys and scoreboard tags both match entity tags;
 * spawn reasons are the platform's spawn reason names such as {@code SPAWNER}. Empty sets match everything.
 */
public record LayMonitorModProtectionRule(String ruleId, int operations, Set<String> entityTypes, Set<String> markerKeys,
                                     Set<String> scoreboardTags, Set<String> worldNames, Set<String> spawnReasons) {
  public LayMonitorModProtectionRule {
    Objects.requireNonNull(ruleId, "ruleId");
    operations = LayMonitorOperations.sanitize(operations);
    entityTypes = entityTypes == null ? Set.of() : Set.copyOf(entityTypes);
    markerKeys = markerKeys == null ? Set.of() : Set.copyOf(markerKeys);
    scoreboardTags = scoreboardTags == null ? Set.of() : Set.copyOf(scoreboardTags);
    worldNames = worldNames == null ? Set.of() : Set.copyOf(worldNames);
    spawnReasons = spawnReasons == null ? Set.of() : Set.copyOf(spawnReasons);
  }

  public static LayMonitorModProtectionRule of(String ruleId, int operations) {
    return new LayMonitorModProtectionRule(ruleId, operations, Set.of(), Set.of(), Set.of(), Set.of(), Set.of());
  }

  public static LayMonitorModProtectionRule of(String ruleId, LayMonitorOperation... operations) {
    return of(ruleId, LayMonitorOperations.of(operations));
  }

  public LayMonitorModProtectionRule withEntityTypes(String... types) {
    return new LayMonitorModProtectionRule(ruleId, operations, Set.of(types), markerKeys, scoreboardTags, worldNames,
        spawnReasons);
  }

  public LayMonitorModProtectionRule withMarkerKeys(String... keys) {
    return new LayMonitorModProtectionRule(ruleId, operations, entityTypes, Set.of(keys), scoreboardTags, worldNames,
        spawnReasons);
  }

  public LayMonitorModProtectionRule withScoreboardTags(String... tags) {
    return new LayMonitorModProtectionRule(ruleId, operations, entityTypes, markerKeys, Set.of(tags), worldNames,
        spawnReasons);
  }

  public LayMonitorModProtectionRule withWorlds(String... worlds) {
    return new LayMonitorModProtectionRule(ruleId, operations, entityTypes, markerKeys, scoreboardTags, Set.of(worlds),
        spawnReasons);
  }

  public LayMonitorModProtectionRule withSpawnReasons(String... reasons) {
    return new LayMonitorModProtectionRule(ruleId, operations, entityTypes, markerKeys, scoreboardTags, worldNames,
        Set.of(reasons));
  }
}
