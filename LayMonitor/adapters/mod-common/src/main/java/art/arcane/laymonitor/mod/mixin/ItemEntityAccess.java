package art.arcane.laymonitor.mod.mixin;

import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.UUID;

@Mixin(ItemEntity.class)
public interface ItemEntityAccess {
    @Accessor("target")
    UUID laymonitor$target();

    @Accessor("age")
    void laymonitor$setAge(int age);
}
