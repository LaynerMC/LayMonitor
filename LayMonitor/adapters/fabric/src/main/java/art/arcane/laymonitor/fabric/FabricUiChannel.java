package art.arcane.laymonitor.fabric;

import art.arcane.laymonitor.mod.network.ModClientLink;
import art.arcane.laymonitor.mod.network.LayMonitorUiPayload;
import art.arcane.laymonitor.mod.network.UiChannel;
import net.fabricmc.fabric.api.networking.v1.ClientboundPlayChannelEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

/** Registers {@code laymonitor:ui} with Fabric networking. Fabric payloads are optional: peers without LayMonitor never see one. */
final class FabricUiChannel implements UiChannel {
    private FabricUiChannel() {
    }

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(LayMonitorUiPayload.TYPE, LayMonitorUiPayload.CLIENTBOUND_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(LayMonitorUiPayload.TYPE, LayMonitorUiPayload.SERVERBOUND_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(LayMonitorUiPayload.TYPE,
                (LayMonitorUiPayload payload, ServerPlayNetworking.Context context) -> ModClientLink.receive(context.player(), payload.data()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ModClientLink.joined(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ModClientLink.left(handler.player));
        ClientboundPlayChannelEvents.REGISTER.register((handler, sender, server, channels) -> {
            if (channels.contains(LayMonitorUiPayload.ID)) {
                ModClientLink.registered(handler.player);
            }
        });
        ModClientLink.channel(new FabricUiChannel());
    }

    @Override
    public boolean open(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, LayMonitorUiPayload.TYPE);
    }

    @Override
    public void send(ServerPlayer player, byte[] payload) {
        ServerPlayNetworking.send(player, new LayMonitorUiPayload(payload));
    }
}
