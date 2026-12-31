package art.arcane.laymonitor.mod.mixin;

import art.arcane.laymonitor.mod.ModChunkHost;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chunk and world unloads for the chunk host's loaded-chunk index and listeners. */
@Mixin(ServerLevel.class)
public abstract class ChunkUnloadHooks {
    @Inject(method = "unload", at = @At("HEAD"), require = 0)
    private void laymonitor$chunkUnloading(LevelChunk chunk, CallbackInfo callback) {
        ModChunkHost.chunkUnloading((ServerLevel) (Object) this, chunk);
    }

    @Inject(method = "close", at = @At("HEAD"), require = 0)
    private void laymonitor$worldUnloading(CallbackInfo callback) {
        ModChunkHost.worldUnloading((ServerLevel) (Object) this);
    }
}
