package art.arcane.laymonitor.fabric.client;

import art.arcane.laymonitor.client.ClientTransport;
import art.arcane.laymonitor.mod.network.LayMonitorUiPayload;
import art.arcane.laymonitor.mod.network.UiClientInbound;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;

/** The client half of {@code laymonitor:ui} on Fabric; Fabric announces the channel to Fabric and Bukkit servers alike. */
public final class FabricClientChannel implements ClientTransport {
    private FabricClientChannel() {
    }

    public static FabricClientChannel register() {
        ClientPlayNetworking.registerGlobalReceiver(LayMonitorUiPayload.ID, (Minecraft minecraft, ClientPacketListener handler,
                FriendlyByteBuf buffer, PacketSender sender) -> UiClientInbound.accept(LayMonitorUiPayload.readClientbound(buffer).data()));
        return new FabricClientChannel();
    }

    @Override
    public boolean open() {
        return Minecraft.getInstance().getConnection() != null && ClientPlayNetworking.canSend(LayMonitorUiPayload.ID);
    }

    @Override
    public void send(byte[] payload) {
        ClientPlayNetworking.send(LayMonitorUiPayload.ID, new LayMonitorUiPayload(payload).buffer());
    }
}
