package art.arcane.laymonitor.neoforge;

import art.arcane.laymonitor.mc.client.KeyFactory;
import art.arcane.laymonitor.mc.client.MinecraftClientPlatform;
import art.arcane.laymonitor.mod.LayMonitorMapsPayload;
import art.arcane.laymonitor.mod.LayMonitorModRuntime;
import art.arcane.laymonitor.mod.network.LayMonitorUiPayload;
import art.arcane.laymonitor.mod.network.UiClientInbound;
import art.arcane.laymonitor.neoforge.client.NeoForgeClientChannel;
import art.arcane.laymonitor.neoforge.client.NeoForgeOwnerLogos;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client entry point; NeoForge constructs it only on a client. */
@Mod(value = LayMonitorModRuntime.ID, dist = Dist.CLIENT)
public final class LayMonitorNeoForgeClient {
    public LayMonitorNeoForgeClient(IEventBus modBus) {
        modBus.addListener((RegisterClientPayloadHandlersEvent event) -> {
            event.register(LayMonitorMapsPayload.TYPE, (payload, context) -> { });
            event.register(LayMonitorUiPayload.TYPE, (LayMonitorUiPayload payload, IPayloadContext context) ->
                    UiClientInbound.accept(payload.data()));
        });
        MinecraftClientPlatform.start("neoforge", FMLPaths.CONFIGDIR.get(), new NeoForgeClientChannel(), new KeyFactory() {
            @Override
            public KeyMapping create(String name, InputConstants.Key key, boolean altModifier, KeyMapping.Category category) {
                return new KeyMapping(name, KeyConflictContext.IN_GAME, altModifier ? KeyModifier.ALT : KeyModifier.NONE, key, category);
            }

            @Override
            public boolean nativeModifiers() {
                return true;
            }
        }, new NeoForgeOwnerLogos());
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            for (KeyMapping mapping : MinecraftClientPlatform.keyMappings()) {
                event.register(mapping);
            }
        });
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAboveAll(MinecraftClientPlatform.hudLayer(),
                (graphics, tracker) -> MinecraftClientPlatform.renderHud(graphics)));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> MinecraftClientPlatform.tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> MinecraftClientPlatform.joined());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> MinecraftClientPlatform.left());
    }
}
