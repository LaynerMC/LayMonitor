package art.arcane.laymonitor.mod;

import net.minecraft.world.entity.Entity;

/**
 * The vanilla spawn reason recorded on an entity when it was created or finalized, by the spawn reason mixins.
 */
public interface ModSpawnReason {
    String laymonitor$spawnReason();

    void laymonitor$setSpawnReason(String reason);

    static void record(Object entity, Enum<?> reason) {
        if (entity instanceof ModSpawnReason holder && reason != null) {
            holder.laymonitor$setSpawnReason(reason.name());
        }
    }

    static String of(Entity entity) {
        return entity instanceof ModSpawnReason holder ? holder.laymonitor$spawnReason() : null;
    }
}
