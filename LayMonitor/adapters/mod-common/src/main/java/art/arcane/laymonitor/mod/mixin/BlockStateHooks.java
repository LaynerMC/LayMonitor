package art.arcane.laymonitor.mod.mixin;

import art.arcane.laymonitor.mod.ModBlockHost;
import art.arcane.laymonitor.mod.ModBlockRef;
import art.arcane.laymonitor.platform.SamplerEventCounters;
import art.arcane.laymonitor.platform.SamplerEventCounters.Counter;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Block physics: every neighbour change a block laymonitors to on the server, cancellable like Bukkit's physics event. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateHooks {
    @Inject(method = "handleNeighborChanged", at = @At("HEAD"), cancellable = true, require = 0)
    private void laymonitor$neighborChanged(Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston,
                                       CallbackInfo callback) {
        SamplerEventCounters counters = SamplerEventCounters.get();
        if (level instanceof ServerLevel serverLevel && counters.isActive(Counter.BLOCK_PHYSICS)) {
            counters.count(Counter.BLOCK_PHYSICS, new ModBlockRef(serverLevel, pos));
        }
        if (!ModBlockHost.allowPhysics(level, pos, (BlockState) (Object) this, block)) {
            callback.cancel();
        }
    }
}
