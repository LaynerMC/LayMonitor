package art.arcane.laymonitor.mod.mixin;

import art.arcane.laymonitor.mod.ModActivationState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Entity.class)
public abstract class EntityActivationState implements ModActivationState {
    @Unique
    private long laymonitor$activatedTick = Integer.MIN_VALUE;

    @Override
    public long laymonitor$activatedTick() {
        return laymonitor$activatedTick;
    }

    @Override
    public void laymonitor$activatedTick(long tick) {
        laymonitor$activatedTick = tick;
    }
}
