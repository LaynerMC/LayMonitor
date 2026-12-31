package art.arcane.laymonitor.mod.mixin;

import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ExperienceOrb.class)
public interface ExperienceOrbAccess {
    @Accessor("value")
    void laymonitor$setValue(int value);
}
