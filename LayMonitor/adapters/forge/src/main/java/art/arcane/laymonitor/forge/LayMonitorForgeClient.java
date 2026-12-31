package art.arcane.laymonitor.forge;

import art.arcane.laymonitor.forge.client.ForgeClientChannel;
import art.arcane.laymonitor.forge.client.ForgeOwnerLogos;
import art.arcane.laymonitor.mc.client.KeyFactory;
import art.arcane.laymonitor.mc.client.MinecraftClientPlatform;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.loading.FMLPaths;

/** Client wiring; {@link LayMonitorForge} calls it only when Forge runs a client. */
final class LayMonitorForgeClient {
    private LayMonitorForgeClient() {
    }

    static void initialize() {
        MinecraftClientPlatform.start("forge", FMLPaths.CONFIGDIR.get(), new ForgeClientChannel(), new KeyFactory() {
            @Override
            public KeyMapping create(String name, InputConstants.Key key, boolean altModifier, KeyMapping.Category category) {
                return new KeyMapping(name, KeyConflictContext.IN_GAME, altModifier ? KeyModifier.ALT : KeyModifier.NONE, key, category, 0);
            }

            @Override
            public boolean nativeModifiers() {
                return true;
            }
        }, new ForgeOwnerLogos());
        RegisterKeyMappingsEvent.BUS.addListener((RegisterKeyMappingsEvent event) -> {
            for (KeyMapping mapping : MinecraftClientPlatform.keyMappings()) {
                event.register(mapping);
            }
        });
        AddGuiOverlayLayersEvent.BUS.addListener((AddGuiOverlayLayersEvent event) -> event.getLayeredDraw()
                .add(MinecraftClientPlatform.hudLayer(), (graphics, tracker) -> MinecraftClientPlatform.renderHud(graphics)));
        TickEvent.ClientTickEvent.Post.BUS.addListener((TickEvent.ClientTickEvent.Post event) -> MinecraftClientPlatform.tick());
        ClientPlayerNetworkEvent.LoggingIn.BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> MinecraftClientPlatform.joined());
        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> MinecraftClientPlatform.left());
    }
}
