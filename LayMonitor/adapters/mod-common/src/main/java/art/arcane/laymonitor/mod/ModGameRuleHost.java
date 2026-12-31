package art.arcane.laymonitor.mod;

import art.arcane.laymonitor.platform.GameRuleHost;
import art.arcane.laymonitor.platform.LayMonitorWorld;
import net.minecraft.server.level.ServerLevel;

final class ModGameRuleHost implements GameRuleHost {
    @Override
    public Integer randomTickSpeed(LayMonitorWorld world) {
        return world.handle() instanceof ServerLevel ? VanillaApi.randomTickSpeed((ServerLevel) world.handle()) : null;
    }

    @Override
    public boolean setRandomTickSpeed(LayMonitorWorld world, int value) {
        if (!(world.handle() instanceof ServerLevel)) {
            return false;
        }
        ServerLevel level = (ServerLevel) world.handle();
        VanillaApi.setRandomTickSpeed(level, value);
        return VanillaApi.randomTickSpeed(level) == value;
    }
}
