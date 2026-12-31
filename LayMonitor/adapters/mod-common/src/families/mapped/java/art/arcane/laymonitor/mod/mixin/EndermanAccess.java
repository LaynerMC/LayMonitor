package art.arcane.laymonitor.mod.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The enderman's screaming and stared-at state, which Paper exposes as provocation. */
@Mixin(EnderMan.class)
public interface EndermanAccess {
    @Accessor("DATA_CREEPY")
    static EntityDataAccessor<Boolean> laymonitor$creepyData() {
        throw new AssertionError();
    }

    @Invoker("isCreepy")
    boolean laymonitor$isCreepy();

    @Invoker("hasBeenStaredAt")
    boolean laymonitor$hasBeenStaredAt();

    @Invoker("setBeingStaredAt")
    void laymonitor$setBeingStaredAt();
}
