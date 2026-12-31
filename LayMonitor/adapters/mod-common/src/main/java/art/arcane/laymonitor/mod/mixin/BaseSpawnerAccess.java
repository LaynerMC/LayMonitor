package art.arcane.laymonitor.mod.mixin;

import net.minecraft.world.level.BaseSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BaseSpawner.class)
public interface BaseSpawnerAccess {
    @Accessor("spawnDelay")
    int laymonitor$spawnDelay();

    @Accessor("spawnDelay")
    void laymonitor$setSpawnDelay(int delay);
}
