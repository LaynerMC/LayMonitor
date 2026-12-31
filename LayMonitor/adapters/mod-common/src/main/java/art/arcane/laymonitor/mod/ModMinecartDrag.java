package art.arcane.laymonitor.mod;

/**
 * CraftBukkit's flying and derailed minecart velocity modifiers, which LayMonitor only ever zeroes: a stopped cart loses
 * all of its motion each tick it spends off rails, on the ground or in the air, until it unloads.
 */
public interface ModMinecartDrag {
    boolean laymonitor$offRailStopped();

    void laymonitor$setOffRailStopped(boolean stopped);
}
