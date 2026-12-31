package art.arcane.laymonitor.mod.network;

import art.arcane.laymonitor.client.protocol.ClientProtocol;
import art.arcane.laymonitor.client.protocol.FrameLimits;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

/** One raw {@code laymonitor:ui} payload, the same bytes a Bukkit plugin message carries. */
public record LayMonitorUiPayload(byte[] data) implements CustomPacketPayload {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(ClientProtocol.NAMESPACE, ClientProtocol.PATH);
    public static final Type<LayMonitorUiPayload> TYPE = new Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, LayMonitorUiPayload> CLIENTBOUND_CODEC = codec(FrameLimits.MAX_S2C_PAYLOAD_BYTES);
    public static final StreamCodec<FriendlyByteBuf, LayMonitorUiPayload> SERVERBOUND_CODEC = codec(FrameLimits.MAX_C2S_PAYLOAD_BYTES);

    public LayMonitorUiPayload {
        Objects.requireNonNull(data, "data");
    }

    @Override
    public Type<LayMonitorUiPayload> type() {
        return TYPE;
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

    private static StreamCodec<FriendlyByteBuf, LayMonitorUiPayload> codec(int maxBytes) {
        return CustomPacketPayload.codec((LayMonitorUiPayload payload, FriendlyByteBuf buffer) -> buffer.writeBytes(payload.data()),
                (FriendlyByteBuf buffer) -> read(buffer, maxBytes));
    }
}
