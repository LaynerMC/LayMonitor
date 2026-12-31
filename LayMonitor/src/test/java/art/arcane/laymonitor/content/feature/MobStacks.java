package art.arcane.laymonitor.content.feature;

import art.arcane.laymonitor.core.integration.GlossEntityOverlayIntegration;
import art.arcane.laymonitor.platform.GameEntity;
import art.arcane.laymonitor.platform.bukkit.BukkitGameEntity;
import art.arcane.laymonitor.platform.bukkit.BukkitMobStackHost;
import art.arcane.laymonitor.platform.bukkit.MobStateAccess;
import org.bukkit.entity.Entity;
import org.mockito.Mockito;

final class MobStacks {
  private MobStacks() {
  }

  static GameEntity entity(Entity entity) {
    return new BukkitGameEntity(entity);
  }

  static FeatureMobStacking feature(GlossEntityOverlayIntegration overlays, MobStateAccess state) {
    return new FeatureMobStacking(new BukkitMobStackHost(overlays, state));
  }

  static BukkitMobStackHost events(FeatureMobStacking feature) {
    BukkitMobStackHost host = new BukkitMobStackHost(Mockito.mock(GlossEntityOverlayIntegration.class), MobStateAccess.detect());
    host.listen(feature);
    return host;
  }
}
