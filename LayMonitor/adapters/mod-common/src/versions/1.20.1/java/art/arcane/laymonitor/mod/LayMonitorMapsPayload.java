package art.arcane.laymonitor.mod;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

/** The raw frame of the optional {@code laymonitor:maps} channel; 1.20.1 channels carry plain buffers, not payload types. */
public record LayMonitorMapsPayload(byte[] data) {
    public static final int MAX_BYTES = 1 << 20;
    public static final ResourceLocation ID = VanillaApi.id(LayMonitorModRuntime.ID, "maps");

    public LayMonitorMapsPayload {
        Objects.requireNonNull(data, "data");
    }

    public static LayMonitorMapsPayload read(FriendlyByteBuf buffer) {
        int length = buffer.readableBytes();
        if (length > MAX_BYTES) {
            throw new IllegalArgumentException("LayMonitor map payload of " + length + " bytes exceeds " + MAX_BYTES);
        }
        byte[] bytes = new byte[length];
        buffer.readBytes(bytes);
        return new LayMonitorMapsPayload(bytes);
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeBytes(data);
    }
}
