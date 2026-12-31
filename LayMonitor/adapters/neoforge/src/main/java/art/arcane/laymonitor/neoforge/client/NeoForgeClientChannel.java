package art.arcane.laymonitor.neoforge.client;

import art.arcane.laymonitor.client.ClientTransport;
import art.arcane.laymonitor.mod.network.LayMonitorUiPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The client half of {@code laymonitor:ui} on NeoForge, which announces optional payloads to NeoForge and Bukkit servers. */
public final class NeoForgeClientChannel implements ClientTransport {
    @Override
    public boolean open() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection != null && connection.hasChannel(LayMonitorUiPayload.TYPE);
    }

    @Override
    public void send(byte[] payload) {
        ClientPacketDistributor.sendToServer(new LayMonitorUiPayload(payload));
    }
}
