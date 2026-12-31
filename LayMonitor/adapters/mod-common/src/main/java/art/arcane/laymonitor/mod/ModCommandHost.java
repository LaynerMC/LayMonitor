package art.arcane.laymonitor.mod;

import art.arcane.laymonitor.client.server.screens.NativeLanguage;
import art.arcane.laymonitor.client.server.screens.NativeScreens;
import art.arcane.laymonitor.api.monitor.configuration.MonitorConfiguration;
import art.arcane.laymonitor.api.benchmark.BenchmarkRunner;
import art.arcane.laymonitor.api.benchmark.BenchmarkTarget;
import art.arcane.laymonitor.content.directorcommand.BridgeCommands;
import art.arcane.laymonitor.content.directorcommand.ChunkCommands;
import art.arcane.laymonitor.content.directorcommand.DebugDump;
import art.arcane.laymonitor.content.directorcommand.DistanceCommands;
import art.arcane.laymonitor.content.directorcommand.EnvironmentCommands;
import art.arcane.laymonitor.content.directorcommand.IntegrationCommands;
import art.arcane.laymonitor.core.bridge.BridgeHealthReport;
import art.arcane.laymonitor.core.pluginapi.PluginApiCommands;
import art.arcane.laymonitor.core.pluginapi.PluginApiPacks;
import art.arcane.laymonitor.core.controller.LayMonitorComponents;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.localization.catalog.RuntimeMessages;
import art.arcane.laymonitor.localization.catalog.CommandMessages;
import art.arcane.laymonitor.localization.catalog.EnvironmentMessages;
import art.arcane.laymonitor.model.SampledChunk;
import art.arcane.laymonitor.platform.CommandHost;
import art.arcane.laymonitor.platform.CommandTargets;
import art.arcane.laymonitor.platform.IntegrationMetricsHost;
import art.arcane.laymonitor.platform.LayMonitorCommandSender;
import art.arcane.laymonitor.platform.LayMonitorPlatforms;
import art.arcane.laymonitor.platform.LayMonitorPlayer;
import art.arcane.laymonitor.util.plugin.VolmitSender;
import art.arcane.volmlib.util.localization.LanguageAudience;
import art.arcane.volmlib.util.localization.MessageArgument;
import art.arcane.volmlib.util.localization.MessageKey;
import art.arcane.volmlib.util.plugin.ComponentText;
import art.arcane.volmlib.util.web.MclogsClient;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;

/**
 * The LayMonitor subcommands a mod server can run. Leaves backed by Bukkit-only systems keep the unavailable reply:
 * monitor, config monitor, monitoring-only, the world actions, dev and test.
 */
final class ModCommandHost implements CommandHost {
    private final MinecraftServer server;
    private final ModMaps maps;
    private final ModLanguageCommand language;
    private final DebugDump debugDump;

    ModCommandHost(MinecraftServer server, ModMaps maps, ModLanguageCommand language) {
        this.server = server;
        this.maps = maps;
        this.language = language;
        this.debugDump = new DebugDump(LayMonitorModRuntime.NAME, laymonitorVersion(), new ModDebugDump(server));
    }

    @Override
    public boolean language(LayMonitorCommandSender sender, String[] arguments) {
        if (arguments.length == 0
                && NativeLanguage.open(sender, null, (String[] picked) -> language.execute(sender, picked))) {
            return true;
        }
        return language.execute(sender, arguments);
    }

    @Override
    public void openLanguage(VolmitSender sender) {
        language(sender.getS(), new String[0]);
    }

    @Override
    public Optional<List<String>> completeLanguage(LayMonitorCommandSender sender, String[] arguments) {
        return Optional.of(language.complete(sender, arguments));
    }

    @Override
    public List<String> rendererIds() {
        return maps.rendererIds();
    }

    @Override
    public void map(VolmitSender sender, String rendererId) {
        LayMonitorPlayer player = sender.player();
        if (player != null && player.handle() instanceof ServerPlayer serverPlayer) {
            maps.map(serverPlayer, rendererId);
        }
    }

    @Override
    public void monitor(VolmitSender sender) {
        ServerPlayer player = serverPlayer(sender);
        Optional<ModPlayerMonitors> monitors = ModPlayerMonitors.current();
        if (player == null || monitors.isEmpty()) {
            return;
        }
        Boolean enabled = monitors.get().toggle(player);
        if (enabled != null) {
            NativeScreens.shared().monitor(player.getUUID(), enabled);
            LayMonitorLanguage.sendPrefixed(sender, enabled ? RuntimeMessages.MONITOR_ENABLED : RuntimeMessages.MONITOR_DISABLED);
        }
    }

    @Override
    public void configMonitor(VolmitSender sender) {
        ServerPlayer player = serverPlayer(sender);
        ModPlayerMonitors.Session session = player == null ? null
                : ModPlayerMonitors.current().map((ModPlayerMonitors monitors) -> monitors.session(player)).orElse(null);
        if (session != null) {
            ModMonitorConfigScreens.open(player, session.getSettings().getMonitorConfiguration(),
                    (MonitorConfiguration configuration) -> session.save());
        }
    }

    @Override
    public void monitoringOnly(VolmitSender sender) {
        if (!(LayMonitorPlatforms.getOrNull() instanceof ModLayMonitorPlatform platform)
                || LayMonitorComponents.features() == null || LayMonitorComponents.features().getFeatures() == null
                || LayMonitorComponents.tweaks() == null || LayMonitorComponents.tweaks().getTweaks() == null) {
            LayMonitorLanguage.sendPrefixed(sender, CommandMessages.MONITORING_ONLY_UNAVAILABLE);
            return;
        }
        boolean monitoringOnly = !platform.components().isMonitoringOnly();
        platform.components().setMonitoringOnly(monitoringOnly);
        LayMonitorLanguage.sendPrefixed(sender, monitoringOnly ? CommandMessages.MONITORING_ONLY_ENABLED : CommandMessages.MONITORING_ONLY_DISABLED);
    }

    @Override
    public void configGui(VolmitSender sender) {
        LayMonitorPlayer player = sender.player();
        if (player != null && player.handle() instanceof ServerPlayer serverPlayer) {
            Optional<ModSettings> settings = ModSettings.current();
            if (settings.isEmpty()) {
                return;
            }
            if (!settings.get().canConfigure(serverPlayer.getUUID())) {
                LayMonitorLanguage.sendPrefixed(sender, CommandMessages.CONFIG_PERMISSION);
                return;
            }
            settings.get().open(serverPlayer);
        }
    }

    @Override
    public List<CommandTargets.Player> players() {
        List<CommandTargets.Player> players = new ArrayList<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            players.add(new CommandTargets.Player(new ModLayMonitorPlayer(player)));
        }
        return players;
    }

    @Override
    public List<CommandTargets.World> worlds() {
        List<CommandTargets.World> worlds = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            worlds.add(target(level));
        }
        return worlds;
    }

    @Override
    public Optional<CommandTargets.World> worldOf(LayMonitorPlayer player) {
        return player.handle() instanceof ServerPlayer serverPlayer ? Optional.of(target(VanillaApi.level(serverPlayer))) : Optional.empty();
    }

    private static CommandTargets.World target(ServerLevel level) {
        return new CommandTargets.World(new ModLayMonitorWorld(level), ModLayMonitorWorld.nameOf(level));
    }

    @Override
    public void benchmark(VolmitSender sender, Set<BenchmarkTarget> targets) {
        BenchmarkRunner.run(sender, targets);
    }

    @Override
    public void bridgeStatus(VolmitSender sender) {
        BridgeCommands.status(sender, new BridgeHealthReport(List.of()));
    }

    @Override
    public void chunkSample(VolmitSender sender) {
        ServerPlayer player = serverPlayer(sender);
        if (player == null) {
            return;
        }
        ServerLevel level = VanillaApi.level(player);
        Optional<SampledChunk> chunk = platform().chunkSamples().chunk(ModLayMonitorWorld.nameOf(level),
                VanillaApi.chunkX(player.chunkPosition()), VanillaApi.chunkZ(player.chunkPosition()));
        if (chunk.isEmpty()) {
            LayMonitorLanguage.sendPrefixed(sender, CommandMessages.CHUNK_NOT_SAMPLED);
            return;
        }
        ChunkCommands.sendSamples(sender, chunk.get());
    }

    @Override
    public void chunkWorst(VolmitSender sender) {
        ServerPlayer player = serverPlayer(sender);
        Optional<SampledChunk> worst = platform().chunkSamples().worst();
        ServerLevel level = worst.isEmpty() ? null : level(worst.get().getWorldKey());
        if (player == null || level == null) {
            LayMonitorLanguage.sendPrefixed(sender, CommandMessages.NO_CHUNKS_SAMPLED);
            return;
        }
        SampledChunk chunk = worst.get();
        double x = (chunk.getChunkX() << 4) + 8.5D;
        double z = (chunk.getChunkZ() << 4) + 8.5D;
        String teleport = String.format(Locale.ROOT, "execute in %s positioned %.1f 0 %.1f positioned over motion_blocking run tp %s ~ ~ ~",
                VanillaApi.dimensionId(level.dimension()), x, z, player.getUUID().toString());
        if (!LayMonitorPlatforms.get().dispatchConsoleCommand(teleport)) {
            LayMonitorPlatforms.get().reportError("Failed to schedule worst sampled chunk teleport", new IllegalStateException(teleport));
        }
        ChunkCommands.sendSamples(sender, chunk);
    }

    @Override
    public void serverDistance(VolmitSender sender, DistanceKind kind, int distance) {
        DistanceCommands.Reply reply = reply(sender);
        if (!DistanceCommands.isValidWorldDistance(kind, distance)) {
            DistanceCommands.invalid(reply, false);
            return;
        }
        if (kind == DistanceKind.SEND) {
            DistanceCommands.unavailable(reply, "server", kind);
            return;
        }
        onServerThread(reply, () -> {
            try {
                if (kind == DistanceKind.VIEW) {
                    platform().viewDistances().setServerViewDistance(distance);
                } else {
                    platform().viewDistances().setServerSimulationDistance(distance);
                }
                DistanceCommands.set(reply, "server", DistanceCommands.SERVER_TARGET, kind, distance);
            } catch (RuntimeException | LinkageError failure) {
                distanceFailed(reply, "server", DistanceCommands.SERVER_TARGET, kind, failure);
            }
        });
    }

    @Override
    public void worldDistance(VolmitSender sender, CommandTargets.World world, DistanceKind kind, int distance) {
        DistanceCommands.Reply reply = reply(sender);
        if (!DistanceCommands.isValidWorldDistance(kind, distance)) {
            DistanceCommands.invalid(reply, false);
            return;
        }
        if (kind == DistanceKind.SEND) {
            DistanceCommands.unavailable(reply, "world", kind);
            return;
        }
        onServerThread(reply, () -> {
            try {
                if (kind == DistanceKind.VIEW) {
                    platform().viewDistances().setViewDistance(world.world(), distance);
                } else {
                    platform().viewDistances().setSimulationDistance(world.world(), distance);
                }
                DistanceCommands.set(reply, "world", world.key(), kind, distance);
            } catch (RuntimeException | LinkageError failure) {
                distanceFailed(reply, "world", world.key(), kind, failure);
            }
        });
    }

    /** Vanilla keeps one distance per level, so players cannot get their own. */
    @Override
    public void playerDistance(VolmitSender sender, CommandTargets.Player player, DistanceKind kind, int distance) {
        DistanceCommands.Reply reply = reply(sender);
        if (!DistanceCommands.isValidPlayerDistance(distance)) {
            DistanceCommands.invalid(reply, true);
            return;
        }
        DistanceCommands.unavailable(reply, "player", kind);
    }

    @Override
    public void environmentInfo(VolmitSender sender) {
        String version = laymonitorVersion();
        String serverVersion = LayMonitorPlatforms.get().platformName() + " " + server.getServerVersion();
        EnvironmentCommands.info(sender, version, serverVersion);
        String summary = EnvironmentCommands.summary(version, serverVersion);
        LayMonitorPlatforms.get().asyncExecutor().execute(() -> uploadEnvironment(sender, summary, version));
    }

    @Override
    public void debugDump(VolmitSender sender, boolean upload) {
        debugDump.request(sender.getS(), upload);
    }

    @Override
    public void debugEntityData(VolmitSender sender) {
        ServerPlayer player = serverPlayer(sender);
        if (player != null) {
            ModDebugDump.entityData(player, sender);
        }
    }

    @Override
    public void pluginApiStatus(VolmitSender sender) {
        PluginApiCommands.status(sender, PluginApiPacks.active());
    }

    @Override
    public void pluginApiReload(VolmitSender sender) {
        PluginApiCommands.reload(sender, PluginApiPacks.active());
    }

    @Override
    public void integrationStatus(VolmitSender sender) {
        Optional<ModIntegrationMetrics> metrics = platform().integrations();
        if (metrics.isEmpty()) {
            LayMonitorLanguage.sendPrefixed(sender, CommandMessages.INTEGRATION_NOT_READY);
            return;
        }
        List<IntegrationCommands.Entry> entries = new ArrayList<>();
        for (String id : metrics.get().ids()) {
            IntegrationMetricsHost.Status status = metrics.get().status(id);
            entries.add(new IntegrationCommands.Entry(id,
                    status == null ? "unknown" : status.health().toLowerCase(Locale.ROOT), "-",
                    status == null ? 0L : metrics.get().refreshedAtMs(),
                    status == null ? "" : status.message()));
        }
        IntegrationCommands.status(sender, entries, null, List.of(), System.currentTimeMillis());
    }

    private void uploadEnvironment(VolmitSender sender, String summary, String version) {
        Runnable reply;
        try {
            URI url = new MclogsClient().publish(summary, "VolmitSoftware - LayMonitor - v" + version, "LaynerMC/LayMonitor/" + version);
            Component link = LayMonitorLanguage.component(EnvironmentMessages.UPLOAD_LINK).clickEvent(ClickEvent.openUrl(url.toString()));
            reply = () -> sender.getS().send(ComponentText.component(link));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            LayMonitorPlatforms.get().warn("LayMonitor environment report upload was interrupted", interrupted);
            reply = () -> LayMonitorLanguage.send(sender, EnvironmentMessages.UPLOAD_FAILED);
        } catch (IOException | RuntimeException failure) {
            LayMonitorPlatforms.get().warn("Unable to upload LayMonitor environment report to mclo.gs", failure);
            reply = () -> LayMonitorLanguage.send(sender, EnvironmentMessages.UPLOAD_FAILED);
        }
        Runnable delivery = reply;
        LayMonitorPlatforms.get().scheduler().global(() -> LanguageAudience.run(sender.getS().playerId().orElse(null), delivery), 0);
    }

    static String laymonitorVersion() {
        try (InputStream input = ModCommandHost.class.getResourceAsStream("laymonitor-mod.properties")) {
            if (input == null) {
                return "unknown";
            }
            Properties properties = new Properties();
            properties.load(input);
            return properties.getProperty("version", "unknown");
        } catch (IOException unreadable) {
            return "unknown";
        }
    }

    private void onServerThread(DistanceCommands.Reply reply, Runnable operation) {
        if (server.isSameThread()) {
            operation.run();
        } else if (!LayMonitorPlatforms.get().scheduler().global(operation, 0)) {
            DistanceCommands.scheduleFailed(reply);
        }
    }

    private static void distanceFailed(DistanceCommands.Reply reply, String scope, String target, DistanceKind kind, Throwable failure) {
        LayMonitorPlatforms.get().reportError(DistanceCommands.failureContext(scope, target, kind), failure);
        DistanceCommands.failed(reply, scope, target, kind);
    }

    private static DistanceCommands.Reply reply(VolmitSender sender) {
        return (MessageKey key, MessageArgument... arguments) -> LayMonitorLanguage.sendPrefixed(sender, key, arguments);
    }

    private ServerLevel level(String worldKey) {
        for (ServerLevel level : server.getAllLevels()) {
            if (ModLayMonitorWorld.nameOf(level).equals(worldKey)) {
                return level;
            }
        }
        return null;
    }

    private static ServerPlayer serverPlayer(VolmitSender sender) {
        LayMonitorPlayer player = sender.player();
        return player != null && player.handle() instanceof ServerPlayer serverPlayer ? serverPlayer : null;
    }

    private static ModLayMonitorPlatform platform() {
        return (ModLayMonitorPlatform) LayMonitorPlatforms.get();
    }
}
