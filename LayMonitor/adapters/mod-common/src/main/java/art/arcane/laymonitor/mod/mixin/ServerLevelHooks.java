package art.arcane.laymonitor.mod.mixin;

import art.arcane.laymonitor.mod.ModEntityEventHost;
import art.arcane.laymonitor.mod.ModItemHost;
import art.arcane.laymonitor.mod.ModLayMonitorWorld;
import art.arcane.laymonitor.mod.ModSpawnHost;
import art.arcane.laymonitor.platform.SamplerEventCounters;
import art.arcane.laymonitor.platform.SamplerEventCounters.Counter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProgressListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
public abstract class ServerLevelHooks {
    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true, require = 0)
    private void laymonitor$joining(Entity entity, CallbackInfoReturnable<Boolean> callback) {
        if (!ModSpawnHost.allowAdd((ServerLevel) (Object) this, entity)) {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "unload", at = @At("HEAD"), require = 0)
    private void laymonitor$unloading(LevelChunk chunk, CallbackInfo callback) {
        SamplerEventCounters.get().count(Counter.CHUNK_UNLOAD, chunk);
    }

    @Inject(method = "save", at = @At("TAIL"), require = 0)
    private void laymonitor$saved(ProgressListener progressListener, boolean flush, boolean noSave, CallbackInfo callback) {
        SamplerEventCounters counters = SamplerEventCounters.get();
        if (!noSave && counters.isActive(Counter.WORLD_SAVE)) {
            counters.count(Counter.WORLD_SAVE, ModLayMonitorWorld.idOf((ServerLevel) (Object) this));
        }
    }

    @Inject(method = "close", at = @At("HEAD"), require = 0)
    private void laymonitor$closing(CallbackInfo callback) {
        SamplerEventCounters.get().count(Counter.WORLD_UNLOAD, (ServerLevel) (Object) this);
    }

    @Inject(method = "addFreshEntity", at = @At("HEAD"), require = 0)
    private void laymonitor$spawning(Entity entity, CallbackInfoReturnable<Boolean> callback) {
        SamplerEventCounters.get().count(Counter.ENTITY_SPAWN, entity);
    }

    // Batch A: items
    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true, require = 0)
    private void laymonitor$adding(Entity entity, CallbackInfoReturnable<Boolean> callback) {
        if (!ModEntityEventHost.allowLaunch(entity)) {
            callback.setReturnValue(false);
            return;
        }
        ModItemHost.adding(entity);
    }

    @Inject(method = "addFreshEntity", at = @At("RETURN"), require = 0)
    private void laymonitor$added(Entity entity, CallbackInfoReturnable<Boolean> callback) {
        ModItemHost.added(entity);
    }
}
