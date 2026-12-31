package art.arcane.laymonitor.fabric;

import art.arcane.laymonitor.mod.LayMonitorMapsPayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

final class FabricMapsChannel {
    private FabricMapsChannel() {
    }

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(LayMonitorMapsPayload.TYPE, LayMonitorMapsPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(LayMonitorMapsPayload.TYPE, LayMonitorMapsPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(LayMonitorMapsPayload.TYPE, (LayMonitorMapsPayload payload, ServerPlayNetworking.Context context) -> { });
    }
}
