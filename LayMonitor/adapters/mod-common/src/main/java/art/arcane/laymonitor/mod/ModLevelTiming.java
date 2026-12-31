package art.arcane.laymonitor.mod;

import art.arcane.laymonitor.platform.timing.WorldTickTimes;

import java.util.UUID;

/** Tick timer that LayMonitor's mixin adds to every server level. Read and reset on the server thread. */
public interface ModLevelTiming {
    /** The ticks timed since the last call, which starts a new window. */
    WorldTickTimes.World laymonitor$drainTicks(UUID id, String key);
}
