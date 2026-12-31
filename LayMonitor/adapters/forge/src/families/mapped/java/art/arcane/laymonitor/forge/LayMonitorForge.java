package art.arcane.laymonitor.forge;

import art.arcane.laymonitor.forge.cost.ForgeEventAttribution;
import art.arcane.laymonitor.forge.cost.ForgeModOwners;
import art.arcane.laymonitor.mod.LayMonitorMapsPayload;
import art.arcane.laymonitor.mod.LayMonitorModRuntime;
import art.arcane.laymonitor.mod.cost.EventAttribution;
import art.arcane.laymonitor.mod.cost.ModCostProbe;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.ChannelBuilder;

@Mod(LayMonitorModRuntime.ID)
public final class LayMonitorForge {
    private final LayMonitorModRuntime runtime = new LayMonitorModRuntime("Forge", FMLPaths.CONFIGDIR.get(), costProbe());

    public LayMonitorForge() {
        ChannelBuilder.named(LayMonitorMapsPayload.TYPE.id()).optional().payloadChannel().play()
                .bidirectional().add(LayMonitorMapsPayload.TYPE, LayMonitorMapsPayload.CODEC.cast(), LayMonitorForge::mapsPayload)
                .build();
        ForgeUiChannel.register();
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> runtime.registerCommands(event.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent event) -> runtime.start(event.getServer()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent.Post event) -> runtime.tick());
        MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> runtime.stop());
        if (FMLEnvironment.dist == Dist.CLIENT) {
            LayMonitorForgeClient.initialize();
        }
    }

    private static ModCostProbe costProbe() {
        EventAttribution events = null;
        String reason = null;
        try {
            events = new ForgeEventAttribution(MinecraftForge.EVENT_BUS);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            reason = failure.getClass().getSimpleName() + ": " + failure.getMessage();
        }
        return new ModCostProbe(new ForgeModOwners(), events, reason);
    }

    private static void mapsPayload(LayMonitorMapsPayload payload, CustomPayloadEvent.Context context) {
        context.setPacketHandled(true);
    }
}
