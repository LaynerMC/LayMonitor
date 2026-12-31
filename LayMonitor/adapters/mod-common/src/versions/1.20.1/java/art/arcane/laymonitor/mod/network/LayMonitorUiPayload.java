package art.arcane.laymonitor.mod.network;

import art.arcane.laymonitor.client.protocol.ClientProtocol;
import art.arcane.laymonitor.client.protocol.FrameLimits;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

/** One raw {@code laymonitor:ui} payload; 1.20.1 channels carry plain buffers, not payload types. */
public record LayMonitorUiPayload(byte[] data) {
    public static final ResourceLocation ID = new ResourceLocation(ClientProtocol.NAMESPACE, ClientProtocol.PATH);

    public LayMonitorUiPayload {
        Objects.requireNonNull(data, "data");
    }

    public FriendlyByteBuf buffer() {
        return new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
    }

    public static LayMonitorUiPayload readClientbound(FriendlyByteBuf buffer) {
        return read(buffer, FrameLimits.MAX_S2C_PAYLOAD_BYTES);
    }

    public static LayMonitorUiPayload readServerbound(FriendlyByteBuf buffer) {
        return read(buffer, FrameLimits.MAX_C2S_PAYLOAD_BYTES);
    }

    /** Reads the rest of the buffer as one payload, refusing payloads over {@code maxBytes}. */
    public static LayMonitorUiPayload read(FriendlyByteBuf buffer, int maxBytes) {
        int length = buffer.readableBytes();
        if (length > maxBytes) {
            throw new IllegalArgumentException(ClientProtocol.CHANNEL + " payload of " + length + " bytes exceeds " + maxBytes);
        }
        byte[] bytes = new byte[length];
        buffer.readBytes(bytes);
        return new LayMonitorUiPayload(bytes);
    }
}
