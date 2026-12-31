package art.arcane.laymonitor.mod.mixin;

import art.arcane.laymonitor.mod.ModMinecartDrag;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The derailed and airborne drag a minecart applies off rails, where CraftBukkit multiplies by its derailed and flying
 * velocity modifiers.
 */
@Mixin(AbstractMinecart.class)
public abstract class AbstractMinecartHooks implements ModMinecartDrag {
    @Unique
    private boolean laymonitor$offRailStopped;

    @Override
    public boolean laymonitor$offRailStopped() {
        return laymonitor$offRailStopped;
    }

    @Override
    public void laymonitor$setOffRailStopped(boolean stopped) {
        laymonitor$offRailStopped = stopped;
    }

    @ModifyArg(method = "comeOffTrack", require = 0, index = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;scale(D)Lnet/minecraft/world/phys/Vec3;"))
    private double laymonitor$offRailDrag(double factor) {
        return laymonitor$offRailStopped ? 0D : factor;
    }
}
