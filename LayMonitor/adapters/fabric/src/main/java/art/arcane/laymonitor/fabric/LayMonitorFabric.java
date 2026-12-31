package art.arcane.laymonitor.fabric;

import art.arcane.laymonitor.fabric.cost.FabricEventWrap;
import art.arcane.laymonitor.fabric.cost.FabricModOwners;
import art.arcane.laymonitor.mod.LayMonitorModRuntime;
import art.arcane.laymonitor.mod.cost.ModCostProbe;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;

public final class LayMonitorFabric implements ModInitializer {
    private final LayMonitorModRuntime runtime = new LayMonitorModRuntime("Fabric", FabricLoader.getInstance().getConfigDir(),
            new ModCostProbe(new FabricModOwners(), new FabricEventWrap(), null));

    @Override
    public void onInitialize() {
        FabricMapsChannel.register();
        FabricUiChannel.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> runtime.registerCommands(dispatcher));
        ServerLifecycleEvents.SERVER_STARTED.register(runtime::start);
        ServerTickEvents.END_SERVER_TICK.register(server -> runtime.tick());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> runtime.stop());
    }
}
