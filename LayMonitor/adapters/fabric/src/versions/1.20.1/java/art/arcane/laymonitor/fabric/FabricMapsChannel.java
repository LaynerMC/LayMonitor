package art.arcane.laymonitor.fabric;

import art.arcane.laymonitor.mod.LayMonitorMapsPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

final class FabricMapsChannel {
    private FabricMapsChannel() {
    }

    static void register() {
        ServerPlayNetworking.registerGlobalReceiver(LayMonitorMapsPayload.ID, (server, player, handler, buffer, sender) -> { });
    }
}
