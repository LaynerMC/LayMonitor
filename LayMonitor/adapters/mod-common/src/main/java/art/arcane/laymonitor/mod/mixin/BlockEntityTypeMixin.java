package art.arcane.laymonitor.mod.mixin;

import art.arcane.laymonitor.mod.cost.CostBucket;
import art.arcane.laymonitor.mod.cost.CostBucketHolder;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BlockEntityType.class)
abstract class BlockEntityTypeMixin implements CostBucketHolder {
    @Unique
    private volatile CostBucket laymonitor$costBucket;

    @Override
    public CostBucket laymonitor$costBucket() {
        return laymonitor$costBucket;
    }

    @Override
    public void laymonitor$costBucket(CostBucket bucket) {
        laymonitor$costBucket = bucket;
    }
}
