package art.arcane.laymonitor.fabric.client;

import art.arcane.laymonitor.client.ClientTransport;
import art.arcane.laymonitor.mod.network.LayMonitorUiPayload;
import art.arcane.laymonitor.mod.network.UiClientInbound;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

/** The client half of {@code laymonitor:ui} on Fabric; Fabric announces the channel to Fabric and Bukkit servers alike. */
public final class FabricClientChannel implements ClientTransport {
    private FabricClientChannel() {
    }

    public static FabricClientChannel register() {
        ClientPlayNetworking.registerGlobalReceiver(LayMonitorUiPayload.TYPE,
                (LayMonitorUiPayload payload, ClientPlayNetworking.Context context) -> UiClientInbound.accept(payload.data()));
        return new FabricClientChannel();
    }

    @Override
    public boolean open() {
        return Minecraft.getInstance().getConnection() != null && ClientPlayNetworking.canSend(LayMonitorUiPayload.TYPE);
    }

    @Override
    public void send(byte[] payload) {
        ClientPlayNetworking.send(new LayMonitorUiPayload(payload));
    }
}
