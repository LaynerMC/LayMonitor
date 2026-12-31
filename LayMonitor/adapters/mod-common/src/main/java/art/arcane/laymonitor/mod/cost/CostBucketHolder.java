package art.arcane.laymonitor.mod.cost;

/** Mixed into block entity and entity types so a tick finds its owner's bucket without a lookup. */
public interface CostBucketHolder {
    CostBucket laymonitor$costBucket();

    void laymonitor$costBucket(CostBucket bucket);
}
