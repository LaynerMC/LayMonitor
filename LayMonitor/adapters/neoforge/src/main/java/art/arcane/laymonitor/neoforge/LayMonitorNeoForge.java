package art.arcane.laymonitor.neoforge;

import art.arcane.laymonitor.mod.LayMonitorMapsPayload;
import art.arcane.laymonitor.mod.LayMonitorModRuntime;
import art.arcane.laymonitor.mod.cost.EventAttribution;
import art.arcane.laymonitor.mod.cost.ModCostProbe;
import art.arcane.laymonitor.neoforge.cost.NeoForgeEventAttribution;
import art.arcane.laymonitor.neoforge.cost.NeoForgeModOwners;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod(LayMonitorModRuntime.ID)
public final class LayMonitorNeoForge {
    private final LayMonitorModRuntime runtime = new LayMonitorModRuntime("NeoForge", FMLPaths.CONFIGDIR.get(), costProbe());

    public LayMonitorNeoForge(IEventBus modBus) {
        modBus.addListener(this::registerPayloads);
        NeoForgeUiChannel.install();
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> runtime.registerCommands(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> runtime.start(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> runtime.tick());
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> runtime.stop());
    }

    private static ModCostProbe costProbe() {
        EventAttribution events = null;
        String reason = null;
        try {
            events = new NeoForgeEventAttribution(NeoForge.EVENT_BUS);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            reason = failure.getClass().getSimpleName() + ": " + failure.getMessage();
        }
        return new ModCostProbe(new NeoForgeModOwners(), events, reason);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.playBidirectional(LayMonitorMapsPayload.TYPE, LayMonitorMapsPayload.CODEC, (payload, context) -> { });
        NeoForgeUiChannel.register(registrar);
    }
}
