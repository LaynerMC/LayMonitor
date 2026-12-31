package art.arcane.laymonitor.mod.mixin;

import art.arcane.laymonitor.mod.cost.NetworkTraffic;
import art.arcane.laymonitor.mod.cost.PacketChannels;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.PacketDecoder;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Counts each decoded packet under its channel namespace. The frame's size is read before decoding; a decoder belongs to
 * one connection and runs on its event loop, so the fields need no synchronisation.
 */
@Mixin(PacketDecoder.class)
public abstract class PacketDecoderHooks {
    @Unique
    private int laymonitor$frameBytes;
    @Unique
    private int laymonitor$decodedBefore;

    @Inject(method = "decode(Lio/netty/channel/ChannelHandlerContext;Lio/netty/buffer/ByteBuf;Ljava/util/List;)V", at = @At("HEAD"), require = 0)
    private void laymonitor$frame(ChannelHandlerContext context, ByteBuf input, List<Object> output, CallbackInfo callback) {
        laymonitor$frameBytes = input.readableBytes();
        laymonitor$decodedBefore = output.size();
    }

    @Inject(method = "decode(Lio/netty/channel/ChannelHandlerContext;Lio/netty/buffer/ByteBuf;Ljava/util/List;)V", at = @At("RETURN"), require = 0)
    private void laymonitor$decoded(ChannelHandlerContext context, ByteBuf input, List<Object> output, CallbackInfo callback) {
        if (NetworkTraffic.active() && output.size() > laymonitor$decodedBefore && output.get(output.size() - 1) instanceof Packet<?> packet) {
            NetworkTraffic.received(PacketChannels.namespace(packet), laymonitor$frameBytes - input.readableBytes());
        }
    }
}
