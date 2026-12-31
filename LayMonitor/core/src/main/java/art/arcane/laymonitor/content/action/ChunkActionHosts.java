package art.arcane.laymonitor.content.action;

import art.arcane.laymonitor.core.controller.ActionController;
import art.arcane.laymonitor.core.controller.LayMonitorComponents;
import art.arcane.laymonitor.platform.ChunkHost;
import art.arcane.laymonitor.platform.EntityHost;
import art.arcane.laymonitor.platform.LayMonitorPlatform;
import art.arcane.laymonitor.platform.LayMonitorPlatforms;
import art.arcane.laymonitor.platform.WorldHost;

final class ChunkActionHosts {
  private static final int DEFAULT_SPEED = 128;

  private ChunkActionHosts() {
  }

  static ChunkHost chunks() {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    return platform == null ? null : platform.chunkHost().orElse(null);
  }

  static WorldHost worlds() {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    return platform == null ? null : platform.worldHost().orElse(null);
  }

  static EntityHost entities() {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    return platform == null ? null : platform.entityHost().orElse(null);
  }

  static int actionSpeed() {
    ActionController controller = LayMonitorComponents.actions();
    return controller == null ? DEFAULT_SPEED : controller.getActionSpeedMultiplier();
  }
}
