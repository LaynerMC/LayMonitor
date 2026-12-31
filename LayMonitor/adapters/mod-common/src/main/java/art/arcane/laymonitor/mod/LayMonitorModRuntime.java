package art.arcane.laymonitor.mod;

import art.arcane.laymonitor.api.metric.internal.PublishedMetricStore;
import art.arcane.laymonitor.core.telemetry.TickerDiagnostics;
import art.arcane.laymonitor.api.entity.EntityPriority;
import art.arcane.laymonitor.api.monitor.MonitoringSettings;
import art.arcane.laymonitor.api.web.HistoryWebMetricsSource;
import art.arcane.laymonitor.api.web.MetricsSerializer;
import art.arcane.laymonitor.api.web.LayMonitorWebServer;
import art.arcane.laymonitor.api.web.WebConfigWatcher;
import art.arcane.laymonitor.client.server.ClientUiService;
import art.arcane.laymonitor.client.server.PlatformClientHost;
import art.arcane.laymonitor.core.controller.ActionController;
import art.arcane.laymonitor.core.controller.FeatureController;
import art.arcane.laymonitor.core.controller.SampleController;
import art.arcane.laymonitor.core.controller.TweakController;
import art.arcane.laymonitor.core.telemetry.RuntimeTelemetry;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.util.plugin.IController;
import art.arcane.laymonitor.mod.cost.ModCostProbe;
import art.arcane.laymonitor.mod.network.ModClientLink;
import art.arcane.laymonitor.platform.LayMonitorPlatforms;
import art.arcane.laymonitor.platform.SamplerEventCounters;
import art.arcane.laymonitor.util.director.LayMonitorDirector;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import org.apache.logging.log4j.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * LayMonitor on a mod server, dedicated or the integrated server of a singleplayer world. Each loader forwards server start,
 * end of server tick, server stop and command registration here. Start binds the mod platform, runs every core sampler
 * with LayMonitor's telemetry and starts LayMonitor Web. Stop releases all of it, so a client can open and close worlds repeatedly.
 */
public final class LayMonitorModRuntime {
    public static final String ID = "laymonitor";
    public static final String NAME = "LayMonitor";
    private static final List<String> COMMAND_LABELS = List.of("laymonitor", "re");
    private static final int CAPTURE_INTERVAL_TICKS = 20;
    private static final Logger LOGGER = LoggerFactory.getLogger(NAME);
    private final String platform;
    private final Path configDirectory;
    private final ModCostProbe costProbe;
    private final LayMonitorDirector director = new LayMonitorDirector();
    private final ModPluginApis pluginApis = new ModPluginApis();
    private static volatile ModTicks pausedTicks;
    private volatile Running running;

    private record Running(ModLayMonitorPlatform platform, ModTicks ticks, ExecutorService async, SampleController samples,
                           LayMonitorWebServer web, ModMaps maps, RuntimeTelemetry telemetry, Components components,
                           WebConfigWatcher webConfig, ModSettings settings, ModConfigHotload hotload,
                           ClientUiService client) {
    }

    /** LayMonitor's optimisation layer: features, tweaks and actions, started after the samplers they read. */
    private record Components(FeatureController features, TweakController tweaks, ActionController actions) {
        void start() {
            features.start();
            tweaks.start();
            actions.start();
        }

        void postStart() {
            features.postStart();
            tweaks.postStart();
            actions.postStart();
        }

        void stop() {
            quietly("LayMonitor actions", actions::stop);
            quietly("LayMonitor tweaks", tweaks::stop);
            quietly("LayMonitor features", features::stop);
        }
    }

    public LayMonitorModRuntime(String platform, Path configDirectory, ModCostProbe costProbe) {
        this.platform = Objects.requireNonNull(platform, "platform");
        this.configDirectory = Objects.requireNonNull(configDirectory, "configDirectory");
        this.costProbe = Objects.requireNonNull(costProbe, "costProbe");
        quietBundledLibraries();
    }

    /** Loaders log every logger at DEBUG to debug.log, and the bundled web server logs each websocket frame there. */
    private static void quietBundledLibraries() {
        try {
            Class<?> configurator = Class.forName("org.apache.logging.log4j.core.config.Configurator");
            configurator.getMethod("setLevel", String.class, Level.class)
                    .invoke(null, "art.arcane.laymonitor.internal", Level.WARN);
        } catch (ReflectiveOperationException | LinkageError failure) {
            LOGGER.debug("LayMonitor could not lower bundled library logging", failure);
        }
    }

    public ModCostProbe costProbe() {
        return costProbe;
    }

    public void start(MinecraftServer server) {
        if (running != null) {
            throw new IllegalStateException(NAME + " is already running");
        }
        File dataFolder = configDirectory.resolve(ID).toFile();
        if (!dataFolder.isDirectory() && !dataFolder.mkdirs()) {
            LOGGER.error("{} could not create {} and did not start", NAME, dataFolder);
            return;
        }
        ModLanguageHost languageHost = new ModLanguageHost(dataFolder);
        ModTicks ticks = new ModTicks(LOGGER::warn);
        ExecutorService async = Executors.newCachedThreadPool(daemonThreads());
        List<Runnable> startupTasks = new ArrayList<>();
        SampleController samples = new SampleController();
        LayMonitorWebServer[] web = new LayMonitorWebServer[1];
        RuntimeTelemetry telemetry = new RuntimeTelemetry(dataFolder, new RuntimeTelemetry.ServerSources() {
            @Override
            public boolean webAvailable() {
                return web[0] != null;
            }

            @Override
            public int activeWebSocketSessions() {
                LayMonitorWebServer server = web[0];
                return server == null ? 0 : server.activeWebSocketSessions();
            }

            @Override
            public PublishedMetricStore publishedStore() {
                return pluginApis.publishedStore();
            }

            @Override
            public TickerDiagnostics ticker() {
                return ticks.diagnostics();
            }
        });
        HistoryWebMetricsSource metrics = new HistoryWebMetricsSource(() -> samples, telemetry::history, new MetricsSerializer());
        ModMaps maps = new ModMaps(server, dataFolder, ticks, () -> samples);
        ModLayMonitorPlatform modPlatform = new ModLayMonitorPlatform(platform, server, dataFolder, LOGGER, ticks, async, startupTasks,
                languageHost, costProbe, () -> samples, () -> web[0], maps, telemetry);
        LayMonitorPlatforms.bind(modPlatform);
        Components components;
        List<IController> coreControllers;
        try {
            languageHost.load();
            EntityPriority.bind(languageHost::priority);
            ModWebHost webHost = new ModWebHost(server, dataFolder, platform, metrics, maps, LOGGER::info, () -> samples, telemetry.host(),
                    languageHost::settings);
            web[0] = new LayMonitorWebServer(webHost);
            WebConfigWatcher webConfig = new WebConfigWatcher(new File(dataFolder, "web.toml"), webHost, web[0]);
            components = new Components(new FeatureController(), new TweakController(), new ActionController());
            coreControllers = List.of(components.features(), components.tweaks(), components.actions(), samples,
                    telemetry.jobs(), telemetry.history(), telemetry.jfr());
            ModSettings settings = new ModSettings(server, dataFolder, languageHost, maps, () -> samples, ticks, coreControllers);
            ModConfigHotload hotload = new ModConfigHotload(server, dataFolder, languageHost, maps, () -> samples, modPlatform, ticks);
            ClientUiService client = new ClientUiService(new PlatformClientHost(web[0], ModPlayerMonitors::monitor,
                    ModCommandHost.laymonitorVersion()));
            running = new Running(modPlatform, ticks, async, samples, web[0], maps, telemetry, components, webConfig, settings, hotload,
                    client);
        } catch (IOException | RuntimeException failure) {
            EntityPriority.bind(null);
            LayMonitorPlatforms.unbind();
            ticks.close();
            async.shutdownNow();
            LOGGER.error("{} could not load its configuration and did not start", NAME, failure);
            return;
        }
        WebConfigWatcher webConfig = running.webConfig();
        ModSettings settings = running.settings();
        ModConfigHotload hotload = running.hotload();
        costProbe.start(server, ticks::later);
        ticks.every(costProbe::tick);
        try {
            LayMonitorLanguage.initialize();
            for (IController controller : coreControllers) {
                controller.loadConfiguration();
            }
            telemetry.startJobs();
            samples.start();
            modPlatform.entityTicker().start();
            ticks.every(modPlatform.entityTicker()::tick);
            components.start();
            for (Runnable task : startupTasks) {
                task.run();
            }
            startupTasks.clear();
            samples.postStart();
            ticks.every(modPlatform.entityKiller()::tick);
            components.postStart();
            telemetry.start(samples);
            ModPathfinding.bind(telemetry.pathfinding());
            maps.start(modPlatform);
            ticks.every(maps::tick);
            ModSettings.bind(settings);
            MonitoringSettings.bind(languageHost::monitoring);
            ModPlayerMonitors monitors = new ModPlayerMonitors(server, new ModMonitorDisplay(server, ticks, modPlatform.components()));
            ModPlayerMonitors.bind(monitors);
            ticks.every(monitors::tick);
            hotload.start();
            ticks.every(hotload::tick);
            modPlatform.ownerCost().start();
            modPlatform.ownerGauges().start();
            modPlatform.worldTimings().start();
            modPlatform.modScheduler().markReady();
            web[0].start();
            web[0].postStart();
            webConfig.start();
            running.client().start();
            ModClientLink.LINK.start();
            pluginApis.start(modPlatform, dataFolder, ticks);
            int[] untilCapture = {CAPTURE_INTERVAL_TICKS};
            ticks.every(() -> {
                if (--untilCapture[0] <= 0) {
                    untilCapture[0] = CAPTURE_INTERVAL_TICKS;
                    modPlatform.ownerCost().publish();
                    modPlatform.ownerGauges().publish();
                    modPlatform.worldTimings().publish();
                    modPlatform.chunkSamples().decayIfDue(System.currentTimeMillis());
                }
            });
        } catch (RuntimeException failure) {
            LOGGER.error("{} failed to start on {}", NAME, platform, failure);
            stop();
            return;
        }
        pausedTicks = ticks;
        LOGGER.info("{} started on {} with {} samplers; configuration in {}", NAME, platform, samples.getSamplers().size(), dataFolder);
    }

    public void tick() {
        Running active = running;
        if (active != null) {
            SamplerEventCounters.get().count(SamplerEventCounters.Counter.SERVER_TICK, null);
            active.ticks().tick();
        }
    }

    /** Runs LayMonitor's queued server-thread work while an empty server is paused. */
    public static void tickWhilePaused() {
        ModTicks ticks = pausedTicks;
        if (ticks != null) {
            ticks.tick();
        }
    }

    public void stop() {
        Running active = running;
        running = null;
        pausedTicks = null;
        if (active == null) {
            return;
        }
        try {
            quietly("LayMonitor config hotload", active.hotload()::stop);
            quietly("LayMonitor player monitors", () -> ModPlayerMonitors.current().ifPresent(ModPlayerMonitors::stop));
            MonitoringSettings.bind(null);
            ModSettings.unbind(active.settings());
            quietly("LayMonitor components", active.platform().components()::disable);
            active.components().stop();
            quietly("LayMonitor entity state", active.platform().entityTicker()::stop);
            EntityPriority.bind(null);
            quietly("LayMonitor entity cleanup", active.platform().entityKiller()::stopAll);
            quietly("LayMonitor server hooks", LayMonitorModRuntime::clearHosts);
            quietly("LayMonitor scheduler", active.platform().modScheduler()::deactivate);
            quietly("LayMonitor Web configuration", active.webConfig()::stop);
            quietly("LayMonitor owner costs", active.platform().ownerCost()::stop);
            quietly("LayMonitor owner gauges", active.platform().ownerGauges()::stop);
            quietly("LayMonitor world timings", active.platform().worldTimings()::stop);
            quietly("LayMonitor cost probe", costProbe::stop);
            quietly("LayMonitor maps", active.maps()::stop);
            quietly("LayMonitor client", active.client()::stop);
            quietly("LayMonitor client link", ModClientLink.LINK::stop);
            quietly("LayMonitor Web", active.web()::stop);
            quietly("LayMonitor API packs", pluginApis::stop);
            ModPathfinding.bind(null);
            quietly("LayMonitor telemetry", () -> active.telemetry().stop(active.samples()));
            quietly("Samplers", active.samples()::stop);
            quietly("LayMonitor language", LayMonitorLanguage::close);
            quietly("LayMonitor ticks", active.ticks()::close);
        } finally {
            active.async().shutdownNow();
            try {
                active.async().awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
            LayMonitorPlatforms.unbind();
        }
    }

    private static void clearHosts() {
        ModHopperHost.clear();
        ModChunkGeneration.clear();
        ModDropHost.clear();
        ModPlayerHost.clear();
        ModBlockHost.clear();
        ModChunkHost.clear();
        ModSpawnHost.clear();
        ModRedstoneHost.clear();
        ModGrowthHost.clear();
        ModFurnaceHost.clear();
        ModExplosionHost.clear();
        ModEntityActivityHost.clear();
        ModMobStackHost.clear();
        ModItemHost.clear();
        ModEntityEventHost.clear();
    }

    private static void quietly(String part, Runnable step) {
        try {
            step.run();
        } catch (RuntimeException failure) {
            LOGGER.warn("{} did not stop cleanly", part, failure);
        }
    }

    public void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        for (String label : COMMAND_LABELS) {
            dispatcher.register(Commands.literal(label)
                    .executes((CommandContext<CommandSourceStack> context) -> run(context.getSource(), label, ""))
                    .then(Commands.argument("arguments", StringArgumentType.greedyString())
                            .suggests((CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) -> suggest(context, builder, label))
                            .executes((CommandContext<CommandSourceStack> context) ->
                                    run(context.getSource(), label, StringArgumentType.getString(context, "arguments")))));
        }
    }

    private int run(CommandSourceStack source, String label, String arguments) {
        if (running == null) {
            source.sendFailure(Component.literal(NAME + " is not running on this server."));
            return 0;
        }
        director.execute(new ModCommandSender(source), label, words(arguments));
        return 1;
    }

    private CompletableFuture<Suggestions> suggest(CommandContext<CommandSourceStack> context, SuggestionsBuilder builder, String label) {
        if (running == null) {
            return builder.buildFuture();
        }
        String remaining = builder.getRemaining();
        SuggestionsBuilder last = builder.createOffset(builder.getStart() + remaining.lastIndexOf(' ') + 1);
        for (String option : director.complete(new ModCommandSender(context.getSource()), label, remaining.split(" ", -1))) {
            last.suggest(option);
        }
        return last.buildFuture();
    }

    /** The words of a command, split as a Bukkit command receives them. */
    static String[] words(String text) {
        return text.isEmpty() ? new String[0] : text.split(" ", -1);
    }

    private static ThreadFactory daemonThreads() {
        AtomicInteger sequence = new AtomicInteger();
        return (Runnable task) -> {
            Thread thread = new Thread(task, "LayMonitor Async " + sequence.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }
}
