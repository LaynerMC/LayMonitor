package art.arcane.laymonitor.fabric;

import art.arcane.laymonitor.mod.network.ModClientLink;
import art.arcane.laymonitor.mod.network.LayMonitorUiPayload;
import art.arcane.laymonitor.mod.network.UiChannel;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.S2CPlayChannelEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

import java.util.List;

/** Registers {@code laymonitor:ui} with Fabric networking. Fabric payloads are optional: peers without it never see one. */
final class FabricUiChannel implements UiChannel {
    private FabricUiChannel() {
    }

    static void register() {
        PayloadTypeRegistry.playS2C().register(LayMonitorUiPayload.TYPE, LayMonitorUiPayload.CLIENTBOUND_CODEC);
        PayloadTypeRegistry.playC2S().register(LayMonitorUiPayload.TYPE, LayMonitorUiPayload.SERVERBOUND_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(LayMonitorUiPayload.TYPE,
                (LayMonitorUiPayload payload, ServerPlayNetworking.Context context) -> ModClientLink.receive(context.player(), payload.data()));
        ModClientLink.channel(new FabricUiChannel());
        ServerPlayConnectionEvents.JOIN.register((ServerGamePacketListenerImpl handler, PacketSender sender, MinecraftServer server) ->
                ModClientLink.joined(handler.player));
        S2CPlayChannelEvents.REGISTER.register((ServerGamePacketListenerImpl handler, PacketSender sender, MinecraftServer server,
                List<ResourceLocation> channels) -> {
            if (channels.contains(LayMonitorUiPayload.ID)) {
                ModClientLink.registered(handler.player);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((ServerGamePacketListenerImpl handler, MinecraftServer server) ->
                ModClientLink.left(handler.player));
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
