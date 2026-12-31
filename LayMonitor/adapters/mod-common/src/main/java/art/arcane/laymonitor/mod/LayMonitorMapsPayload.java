package art.arcane.laymonitor.mod;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.Objects;

/** The raw frame of the optional {@code laymonitor:maps} channel; vanilla clients never receive it. */
public record LayMonitorMapsPayload(byte[] data) implements CustomPacketPayload {
    public static final int MAX_BYTES = 1 << 20;
    public static final Type<LayMonitorMapsPayload> TYPE = new Type<>(VanillaApi.id(LayMonitorModRuntime.ID, "maps"));
    public static final StreamCodec<FriendlyByteBuf, LayMonitorMapsPayload> CODEC = CustomPacketPayload.codec(
            (LayMonitorMapsPayload payload, FriendlyByteBuf buffer) -> buffer.writeBytes(payload.data()), LayMonitorMapsPayload::read);

    public LayMonitorMapsPayload {
        Objects.requireNonNull(data, "data");
    }

    private static LayMonitorMapsPayload read(FriendlyByteBuf buffer) {
        int length = buffer.readableBytes();
        if (length > MAX_BYTES) {
            throw new IllegalArgumentException("LayMonitor map payload of " + length + " bytes exceeds " + MAX_BYTES);
        }
        byte[] bytes = new byte[length];
        buffer.readBytes(bytes);
        return new LayMonitorMapsPayload(bytes);
    }

    @Override
    public Type<LayMonitorMapsPayload> type() {
        return TYPE;
    }
}
