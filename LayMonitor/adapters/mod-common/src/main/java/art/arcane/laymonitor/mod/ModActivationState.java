package art.arcane.laymonitor.mod;

/**
 * The server tick until which LayMonitor's activation range keeps an entity active, added to every entity by
 * LayMonitor's entity activation mixin.
 */
public interface ModActivationState {
    long laymonitor$activatedTick();

    void laymonitor$activatedTick(long tick);
}
