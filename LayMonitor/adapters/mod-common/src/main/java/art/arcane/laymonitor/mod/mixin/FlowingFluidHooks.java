package art.arcane.laymonitor.mod.mixin;

import art.arcane.laymonitor.mod.ModBlockHost;
import art.arcane.laymonitor.platform.SamplerEventCounters;
import art.arcane.laymonitor.platform.SamplerEventCounters.Counter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FlowingFluid.class)
public abstract class FlowingFluidHooks {
    @Inject(method = "spreadTo", at = @At("HEAD"), require = 0)
    private void laymonitor$spreading(LevelAccessor level, BlockPos pos, BlockState state, Direction direction, FluidState target,
                                 CallbackInfo callback) {
        SamplerEventCounters counters = SamplerEventCounters.get();
        counters.count(Counter.FLUID_FLOW, pos);
        counters.count(Counter.FLUID_EVENT, pos);
    }

    @Inject(method = "spreadTo", at = @At("HEAD"), cancellable = true, require = 0)
    private void laymonitor$flowing(LevelAccessor level, BlockPos pos, BlockState state, Direction direction, FluidState target,
                               CallbackInfo callback) {
        if (!ModBlockHost.allowFlow(level, pos, direction, state)) {
            callback.cancel();
        }
    }
}
