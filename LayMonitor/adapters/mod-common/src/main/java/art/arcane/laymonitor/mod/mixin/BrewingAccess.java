package art.arcane.laymonitor.mod.mixin;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BrewingStandBlockEntity.class)
public interface BrewingAccess {
    @Accessor("brewTime")
    int laymonitor$brewTime();

    @Accessor("brewTime")
    void laymonitor$setBrewTime(int value);

    @Accessor("fuel")
    int laymonitor$fuel();

    @Accessor("items")
    NonNullList<ItemStack> laymonitor$items();
}
