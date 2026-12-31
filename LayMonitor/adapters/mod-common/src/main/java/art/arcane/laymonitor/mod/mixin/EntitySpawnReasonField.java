package art.arcane.laymonitor.mod.mixin;

import art.arcane.laymonitor.mod.ModSpawnReason;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Entity.class)
public abstract class EntitySpawnReasonField implements ModSpawnReason {
    @Unique
    private String laymonitor$spawnReason;

    @Override
    public String laymonitor$spawnReason() {
        return laymonitor$spawnReason;
    }

    @Override
    public void laymonitor$setSpawnReason(String reason) {
        laymonitor$spawnReason = reason;
    }
}
