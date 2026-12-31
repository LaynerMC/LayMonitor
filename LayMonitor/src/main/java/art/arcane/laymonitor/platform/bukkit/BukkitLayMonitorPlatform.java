package art.arcane.laymonitor.platform.bukkit;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.web.LayMonitorWebServer;
import art.arcane.laymonitor.core.controller.WebController;
import art.arcane.laymonitor.core.controller.EventController;
import art.arcane.laymonitor.platform.CapabilityRefusal;
import art.arcane.laymonitor.platform.CommandHost;
import art.arcane.laymonitor.platform.BlockHost;
import art.arcane.laymonitor.platform.GrowthHost;
import art.arcane.laymonitor.platform.RedstoneHost;
import art.arcane.laymonitor.platform.SpawnHost;
import art.arcane.laymonitor.platform.ExplosionHost;
import art.arcane.laymonitor.platform.FurnaceHost;
import art.arcane.laymonitor.platform.ComponentHost;
import art.arcane.laymonitor.platform.EntityActivityHost;
import art.arcane.laymonitor.platform.EntityHost;
import art.arcane.laymonitor.platform.MobStackHost;
import art.arcane.laymonitor.core.integration.GlossEntityOverlayIntegration;
import art.arcane.laymonitor.platform.EntityEventHost;
import art.arcane.laymonitor.platform.EntityHost;
import art.arcane.laymonitor.platform.ItemHost;
import art.arcane.laymonitor.platform.VehicleHost;
import art.arcane.laymonitor.platform.HopperHost;
import art.arcane.laymonitor.platform.ViewDistanceHost;
import art.arcane.laymonitor.platform.ChunkHeatmapHost;
import art.arcane.laymonitor.platform.ChunkHost;
import art.arcane.laymonitor.platform.DropHost;
import art.arcane.laymonitor.platform.GameRuleHost;
import art.arcane.laymonitor.platform.IncidentHost;
import art.arcane.laymonitor.platform.IntegrationMetricsHost;
import art.arcane.laymonitor.platform.MapAnchorHost;
import art.arcane.laymonitor.platform.MapDataHost;
import art.arcane.laymonitor.platform.PlayerHost;
import art.arcane.laymonitor.platform.ShorthandHost;
import art.arcane.laymonitor.platform.WorldHost;
import art.arcane.laymonitor.platform.LanguageHost;
import art.arcane.laymonitor.platform.LayMonitorCommandSender;
import art.arcane.laymonitor.platform.bukkit.command.BukkitCommandHost;
import art.arcane.laymonitor.platform.PlatformCapability;
import art.arcane.laymonitor.platform.PlatformKind;
import art.arcane.laymonitor.content.sampler.BukkitWorldStatsHost;
import art.arcane.laymonitor.platform.PlatformScheduler;
import art.arcane.laymonitor.platform.ProfilerHost;
import art.arcane.laymonitor.platform.PlayerStatsHost;
import art.arcane.laymonitor.platform.RegistryHost;
import art.arcane.laymonitor.platform.RuntimeStatsHost;
import art.arcane.laymonitor.platform.SamplerHost;
import art.arcane.laymonitor.platform.TickStatsHost;
import art.arcane.laymonitor.platform.WorldStatsHost;
import art.arcane.laymonitor.platform.LayMonitorPlatform;
import art.arcane.laymonitor.platform.LayMonitorPlayer;
import art.arcane.laymonitor.platform.LayMonitorWorld;
import art.arcane.laymonitor.platform.cost.OwnerCostProbe;
import art.arcane.laymonitor.util.common.scheduling.J;
import art.arcane.laymonitor.util.common.scheduling.LayMonitorExecutors;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.function.Supplier;

public final class BukkitLayMonitorPlatform implements LayMonitorPlatform {
  private static final BukkitLayMonitorPlatform INSTANCE = new BukkitLayMonitorPlatform();

  private final PlatformScheduler scheduler = new BukkitPlatformScheduler();
  private final SamplerHost samplerHost = new BukkitSamplerHost();
  private final RegistryHost registryHost = new BukkitRegistryHost();
  private final TickStatsHost tickStatsHost = new BukkitTickStatsHost();
  private final WorldStatsHost worldStatsHost = new BukkitWorldStatsHost();
  private final PlayerStatsHost playerStatsHost = new BukkitPlayerStatsHost();
  private final RuntimeStatsHost runtimeStatsHost = new BukkitRuntimeStatsHost();
  private final CommandHost commandHost = new BukkitCommandHost();
  private final LanguageHost languageHost = new BukkitLanguageHost();
  private final ComponentHost componentHost = new BukkitComponentHost();
  private final WorldHost worldHost = new BukkitWorldHost();
  private final EntityHost entityHost = new BukkitEntityHost();
  private final HopperHost hopperHost = new BukkitHopperHost();
  private final ViewDistanceHost viewDistanceHost = new BukkitViewDistanceHost();
  // Batch A: items
  private final ItemHost itemHost = new BukkitItemHost();
  private final VehicleHost vehicleHost = new BukkitVehicleHost();
  private final EntityEventHost entityEventHost = new BukkitEntityEventHost();
  // Batch A: ai
  private final EntityActivityHost entityActivityHost = new BukkitEntityActivityHost();
  // Batch A: mobs
  private volatile MobStackHost mobStackHost;
  private final ChunkHost chunkHost = new BukkitChunkHost();
  private final PlayerHost playerHost = new BukkitPlayerHost();
  private final IncidentHost incidentHost = new BukkitIncidentHost();
  private final GameRuleHost gameRuleHost = new BukkitGameRuleHost();
  private final DropHost dropHost = new BukkitDropHost();
  private final ShorthandHost shorthandHost = new BukkitShorthandHost();
  private final MapDataHost mapDataHost = new BukkitMapDataHost();
  private volatile ProfilerHost profilerHost;

  private final BlockHost blockHost = new BukkitBlockHost();
  private final GrowthHost growthHost = new BukkitGrowthHost();
  private final RedstoneHost redstoneHost = new BukkitRedstoneHost();
  private final SpawnHost spawnHost = new BukkitSpawnHost();
  private final ExplosionHost explosionHost = new BukkitExplosionHost();
  private final FurnaceHost furnaceHost = new BukkitFurnaceHost();

  public static BukkitLayMonitorPlatform instance() {
    return INSTANCE;
  }

  @Override
  public PlatformKind kind() {
    return PlatformKind.BUKKIT;
  }

  @Override
  public String platformName() {
    try {
      String name = Bukkit.getName();
      return name == null || name.isBlank() ? "Bukkit" : name;
    } catch (Throwable ignored) {
      return "Bukkit";
    }
  }

  @Override
  public String minecraftVersion() {
    try {
      String version = Bukkit.getBukkitVersion();
      if (version == null) {
        return "";
      }
      int dash = version.indexOf('-');
      return dash < 0 ? version : version.substring(0, dash);
    } catch (Throwable ignored) {
      return "";
    }
  }

  @Override
  public File dataFolder() {
    LayMonitor laymonitor = LayMonitor.instance;
    return laymonitor == null ? null : laymonitor.getDataFolder();
  }

  @Override
  public PlatformScheduler scheduler() {
    return scheduler;
  }

  @Override
  public ExecutorService asyncExecutor() {
    return LayMonitorExecutors.async();
  }

  @Override
  public void info(String message) {
    LayMonitor.info(message);
  }

  @Override
  public void warn(String message) {
    LayMonitor.warn(message);
  }

  @Override
  public void warn(String message, Throwable failure) {
    LayMonitor.warn(message, failure);
  }

  @Override
  public void verbose(String message) {
    LayMonitor.verbose(message);
  }

  @Override
  public void verbose(Supplier<String> message) {
    LayMonitor.verbose(message);
  }

  @Override
  public void reportError(String context, Throwable failure) {
    LayMonitor.reportError(context, failure);
  }

  @Override
  public void reportError(Throwable failure) {
    LayMonitor.reportError(failure);
  }

  @Override
  public Optional<CapabilityRefusal> unavailable(PlatformCapability capability) {
    return Optional.empty();
  }

  @Override
  public boolean dispatchConsoleCommand(String command) {
    Boolean dispatched = J.sResult(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
    return Boolean.TRUE.equals(dispatched);
  }

  @Override
  public Optional<LayMonitorPlayer> player(UUID id) {
    if (id == null) {
      return Optional.empty();
    }
    Player player = Bukkit.getPlayer(id);
    return player == null ? Optional.empty() : Optional.of(new BukkitLayMonitorPlayer(player));
  }

  @Override
  public Optional<LayMonitorPlayer> player(Object handle) {
    if (handle instanceof LayMonitorPlayer player) {
      return Optional.of(player);
    }
    return handle instanceof Player player ? Optional.of(new BukkitLayMonitorPlayer(player)) : Optional.empty();
  }

  @Override
  public Optional<LayMonitorWorld> world(String name) {
    if (name == null) {
      return Optional.empty();
    }
    World world = Bukkit.getWorld(name);
    return world == null ? Optional.empty() : Optional.of(new BukkitLayMonitorWorld(world));
  }

  @Override
  public Optional<LayMonitorWorld> world(Object handle) {
    if (handle instanceof LayMonitorWorld world) {
      return Optional.of(world);
    }
    return handle instanceof World world ? Optional.of(new BukkitLayMonitorWorld(world)) : Optional.empty();
  }

  @Override
  public Optional<LayMonitorWebServer> webServer() {
    LayMonitor laymonitor = LayMonitor.instance;
    return laymonitor == null ? Optional.empty() : Optional.ofNullable(LayMonitor.controller(WebController.class));
  }

  // Sampler hosts

  @Override
  public Optional<SamplerHost> samplerHost() {
    return Optional.of(samplerHost);
  }

  @Override
  public Optional<RegistryHost> registryHost() {
    return Optional.of(registryHost);
  }

  @Override
  public Optional<TickStatsHost> tickStatsHost() {
    return Optional.of(tickStatsHost);
  }

  @Override
  public Optional<WorldStatsHost> worldStatsHost() {
    return Optional.of(worldStatsHost);
  }

  @Override
  public Optional<PlayerStatsHost> playerStatsHost() {
    return Optional.of(playerStatsHost);
  }

  @Override
  public Optional<RuntimeStatsHost> runtimeStatsHost() {
    return Optional.of(runtimeStatsHost);
  }

  @Override
  public Optional<OwnerCostProbe> ownerCostProbe() {
    EventController controller = LayMonitor.instance == null ? null : LayMonitor.controller(EventController.class);
    return Optional.ofNullable(controller);
  }

  @Override
  public Optional<ProfilerHost> profilerHost() {
    ProfilerHost current = profilerHost;
    if (current == null) {
      current = new BukkitProfilerHost();
      profilerHost = current;
    }
    return Optional.of(current);
  }

  @Override
  public Optional<LayMonitorCommandSender> commandSender(Object handle) {
    if (handle instanceof LayMonitorCommandSender sender) {
      return Optional.of(sender);
    }
    return handle instanceof CommandSender sender ? Optional.of(new BukkitCommandSender(sender)) : Optional.empty();
  }

  @Override
  public Optional<ComponentHost> componentHost() {
    return Optional.of(componentHost);
  }

  @Override
  public Optional<WorldHost> worldHost() {
    return Optional.of(worldHost);
  }

  @Override
  public Optional<EntityHost> entityHost() {
    return Optional.of(entityHost);
  }

  @Override
  public Optional<HopperHost> hopperHost() {
    return Optional.of(hopperHost);
  }

  @Override
  public Optional<ViewDistanceHost> viewDistanceHost() {
    return Optional.of(viewDistanceHost);
  }

  // Batch A: items
  @Override
  public Optional<ItemHost> itemHost() {
    return Optional.of(itemHost);
  }

  @Override
  public Optional<VehicleHost> vehicleHost() {
    return Optional.of(vehicleHost);
  }

  @Override
  public Optional<EntityEventHost> entityEventHost() {
    return Optional.of(entityEventHost);
  }

  // Batch A: ai
  @Override
  public Optional<EntityActivityHost> entityActivityHost() {
    return Optional.of(entityActivityHost);
  }

  // Batch A: mobs
  @Override
  public Optional<MobStackHost> mobStackHost() {
    MobStackHost host = mobStackHost;
    if (host == null) {
      synchronized (this) {
        host = mobStackHost;
        if (host == null) {
          host = new BukkitMobStackHost(new GlossEntityOverlayIntegration(), MobStateAccess.detect());
          mobStackHost = host;
        }
      }
    }
    return Optional.of(host);
  }

  // Chunks, players, world rules and maps

  @Override
  public Optional<ChunkHost> chunkHost() {
    return Optional.of(chunkHost);
  }

  @Override
  public Optional<PlayerHost> playerHost() {
    return Optional.of(playerHost);
  }

  @Override
  public Optional<IncidentHost> incidentHost() {
    return Optional.of(incidentHost);
  }

  @Override
  public Optional<GameRuleHost> gameRuleHost() {
    return Optional.of(gameRuleHost);
  }

  @Override
  public Optional<DropHost> dropHost() {
    return Optional.of(dropHost);
  }

  @Override
  public Optional<ShorthandHost> shorthandHost() {
    return Optional.of(shorthandHost);
  }

  @Override
  public Optional<IntegrationMetricsHost> integrationMetricsHost() {
    return Optional.of(BukkitIntegrationMetricsHost.INSTANCE);
  }

  @Override
  public Optional<ChunkHeatmapHost> chunkHeatmapHost() {
    return Optional.of(BukkitChunkHeatmapHost.INSTANCE);
  }

  @Override
  public Optional<MapAnchorHost> mapAnchorHost() {
    return Optional.of(BukkitMapAnchorHost.INSTANCE);
  }

  @Override
  public Optional<MapDataHost> mapDataHost() {
    return Optional.of(mapDataHost);
  }

  @Override
  public Optional<CommandHost> commandHost() {
    return Optional.of(commandHost);
  }

  @Override
  public Optional<LanguageHost> languageHost() {
    return Optional.of(languageHost);
  }

  // Block, redstone, spawn and explosion hosts

  @Override
  public Optional<BlockHost> blockHost() {
    return Optional.of(blockHost);
  }

  @Override
  public Optional<GrowthHost> growthHost() {
    return Optional.of(growthHost);
  }

  @Override
  public Optional<RedstoneHost> redstoneHost() {
    return Optional.of(redstoneHost);
  }

  @Override
  public Optional<SpawnHost> spawnHost() {
    return Optional.of(spawnHost);
  }


  @Override
  public Optional<ExplosionHost> explosionHost() {
    return Optional.of(explosionHost);
  }

  @Override
  public Optional<FurnaceHost> furnaceHost() {
    return Optional.of(furnaceHost);
  }
}
