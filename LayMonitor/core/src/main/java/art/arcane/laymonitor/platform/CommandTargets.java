package art.arcane.laymonitor.platform;

import java.util.Objects;

/**
 * Command argument types. Director help prints a parameter's simple class name, so these keep the names players
 * already see: Player, World and LayMonitorRenderer.
 */
public final class CommandTargets {
  private CommandTargets() {
  }

  public record Player(LayMonitorPlayer player) {
    public Player {
      Objects.requireNonNull(player, "player");
    }

    public String name() {
      return player.name();
    }
  }

  /**
   * A loaded world and its namespaced key, such as {@code minecraft:overworld}.
   */
  public record World(LayMonitorWorld world, String key) {
    public World {
      Objects.requireNonNull(world, "world");
      Objects.requireNonNull(key, "key");
    }

    public String name() {
      return world.name();
    }

    public String keyPath() {
      int separator = key.indexOf(':');
      return separator < 0 ? key : key.substring(separator + 1);
    }
  }

  public record LayMonitorRenderer(String id) {
    public LayMonitorRenderer {
      Objects.requireNonNull(id, "id");
    }

    public String getId() {
      return id;
    }
  }

  public record Feature(String id) {
    public Feature {
      Objects.requireNonNull(id, "id");
    }
  }

  public record Tweak(String id) {
    public Tweak {
      Objects.requireNonNull(id, "id");
    }
  }
}
