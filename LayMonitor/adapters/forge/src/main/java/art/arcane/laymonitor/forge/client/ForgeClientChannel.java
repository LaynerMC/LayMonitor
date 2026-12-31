package art.arcane.laymonitor.forge.client;

import art.arcane.laymonitor.client.ClientTransport;
import art.arcane.laymonitor.forge.ForgeUiChannel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

/** The client half of {@code laymonitor:ui} on Forge, over the channel {@link ForgeUiChannel} registered. */
public final class ForgeClientChannel implements ClientTransport {
    @Override
    public boolean open() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection != null && ForgeUiChannel.remotePresent(connection.getConnection());
    }

    @Override
    public void send(byte[] payload) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            ForgeUiChannel.sendToServer(connection.getConnection(), payload);
        }
    }
}
