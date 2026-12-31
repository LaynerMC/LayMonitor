package art.arcane.laymonitor.mod.mixin;

import art.arcane.laymonitor.mod.ModSpawnHost;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Animal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Animal.class)
public abstract class BreedingHooks {
    @Inject(method = "spawnChildFromBreeding", at = @At("HEAD"), require = 0)
    private void laymonitor$breeding(ServerLevel level, Animal partner, CallbackInfo callback) {
        ModSpawnHost.enter("BREEDING");
    }

    @Inject(method = "spawnChildFromBreeding", at = @At("RETURN"), require = 0)
    private void laymonitor$bred(ServerLevel level, Animal partner, CallbackInfo callback) {
        ModSpawnHost.exit();
    }
}
