package art.arcane.laymonitor.mod.mixin;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractFurnaceBlockEntity.class)
public interface FurnaceAccess {
    @Accessor("litTime")
    int laymonitor$litTime();

    @Accessor("litTime")
    void laymonitor$setLitTime(int value);

    @Accessor("cookingProgress")
    int laymonitor$cookingTimer();

    @Accessor("cookingProgress")
    void laymonitor$setCookingTimer(int value);

    @Accessor("cookingTotalTime")
    int laymonitor$cookingTotalTime();

    @Accessor("items")
    NonNullList<ItemStack> laymonitor$items();
}
