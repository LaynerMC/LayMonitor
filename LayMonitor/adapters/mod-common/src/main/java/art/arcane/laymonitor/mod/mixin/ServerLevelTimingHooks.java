package art.arcane.laymonitor.mod.mixin;

import art.arcane.laymonitor.mod.ModLevelTiming;
import art.arcane.laymonitor.mod.ModWorldTimings;
import art.arcane.laymonitor.platform.timing.WorldTickTimes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProgressListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;
import java.util.function.BooleanSupplier;

/** Times each level's tick and save on the server thread. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelTimingHooks implements ModLevelTiming {
    @Unique
    private long laymonitor$tickStarted;
    @Unique
    private long laymonitor$tickNanos;
    @Unique
    private long laymonitor$tickMaxNanos;
    @Unique
    private int laymonitor$ticks;
    @Unique
    private long laymonitor$saveStarted;

    @Inject(method = "tick(Ljava/util/function/BooleanSupplier;)V", at = @At("HEAD"), require = 0)
    private void laymonitor$tickStarting(BooleanSupplier haveTime, CallbackInfo callback) {
        laymonitor$tickStarted = System.nanoTime();
    }

    @Inject(method = "tick(Ljava/util/function/BooleanSupplier;)V", at = @At("RETURN"), require = 0)
    private void laymonitor$tickFinished(BooleanSupplier haveTime, CallbackInfo callback) {
        long elapsed = System.nanoTime() - laymonitor$tickStarted;
        laymonitor$tickNanos += elapsed;
        laymonitor$ticks++;
        if (elapsed > laymonitor$tickMaxNanos) {
            laymonitor$tickMaxNanos = elapsed;
        }
    }

    @Inject(method = "save", at = @At("HEAD"), require = 0)
    private void laymonitor$saveStarting(ProgressListener progressListener, boolean flush, boolean noSave, CallbackInfo callback) {
        laymonitor$saveStarted = System.nanoTime();
    }

    @Inject(method = "save", at = @At("TAIL"), require = 0)
    private void laymonitor$saveFinished(ProgressListener progressListener, boolean flush, boolean noSave, CallbackInfo callback) {
        if (!noSave) {
            ModWorldTimings.levelSaved((ServerLevel) (Object) this, System.nanoTime() - laymonitor$saveStarted);
        }
    }

    @Override
    public WorldTickTimes.World laymonitor$drainTicks(UUID id, String key) {
        WorldTickTimes.World measured = WorldTickTimes.World.measured(id, key, laymonitor$ticks, laymonitor$tickNanos, laymonitor$tickMaxNanos);
        laymonitor$ticks = 0;
        laymonitor$tickNanos = 0L;
        laymonitor$tickMaxNanos = 0L;
        return measured;
    }
}
