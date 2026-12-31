package art.arcane.laymonitor.mod.mixin;

import art.arcane.laymonitor.mod.ModAwareness;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobHooks implements ModAwareness {
    @Shadow
    @Final
    protected GoalSelector goalSelector;

    @Unique
    private boolean laymonitor$aware = true;

    @Override
    public boolean laymonitor$isAware() {
        return laymonitor$aware;
    }

    @Override
    public void laymonitor$setAware(boolean aware) {
        laymonitor$aware = aware;
    }

    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true, require = 0)
    private void laymonitor$skipUnawareAi(CallbackInfo callback) {
        if (laymonitor$aware) {
            return;
        }
        Mob mob = (Mob) (Object) this;
        Goal floating = laymonitor$floatGoal();
        if (floating != null) {
            if (floating.canUse()) {
                floating.tick();
            }
            mob.getJumpControl().tick();
        }
        callback.cancel();
    }

    @Unique
    private Goal laymonitor$floatGoal() {
        for (WrappedGoal wrapped : goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof FloatGoal) {
                return wrapped.getGoal();
            }
        }
        return null;
    }
}
