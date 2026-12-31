package art.arcane.laymonitor.proxy;

import art.arcane.laymonitor.api.sampler.Sampler;
import art.arcane.laymonitor.api.web.LayMonitorWebServer;
import art.arcane.laymonitor.core.controller.SampleController;
import art.arcane.laymonitor.core.telemetry.HostTelemetrySnapshot;
import art.arcane.laymonitor.core.telemetry.RuntimeTelemetry;
import art.arcane.laymonitor.platform.CapabilityRefusal;
import art.arcane.laymonitor.platform.CommandHost;
import art.arcane.laymonitor.platform.EventMeasurement;
import art.arcane.laymonitor.platform.LanguageHost;
import art.arcane.laymonitor.platform.PlatformCapability;
import art.arcane.laymonitor.platform.PlatformKind;
import art.arcane.laymonitor.platform.PlatformScheduler;
import art.arcane.laymonitor.platform.PlayerStatsHost;
import art.arcane.laymonitor.platform.LayMonitorCommandSender;
import art.arcane.laymonitor.platform.LayMonitorPlatform;
import art.arcane.laymonitor.platform.RegistryHost;
import art.arcane.laymonitor.platform.RuntimeStatsHost;
import art.arcane.laymonitor.platform.SamplerHost;
import com.google.common.util.concurrent.AtomicDouble;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.function.Supplier;
import java.util.logging.Level;

/** LayMonitor's platform on Velocity or BungeeCord: no worlds or ticks, just the proxy's JVM, host and players. */
final class ProxyLayMonitorPlatform implements LayMonitorPlatform {
  private final ProxyHost host;
  private final ProxyScheduler scheduler;
  private final ExecutorService async;
  private final LanguageHost languageHost;
  private final RegistryHost registryHost;
  private final SamplerHost samplerHost;
  private final PlayerStatsHost playerStatsHost;
  private final RuntimeStatsHost runtimeStatsHost;
  private final Supplier<LayMonitorWebServer> webServer;

  ProxyLayMonitorPlatform(ProxyHost host, ProxyScheduler scheduler, ExecutorService async, LanguageHost languageHost,
                     List<Runnable> startupTasks, Supplier<SampleController> samples, RuntimeTelemetry telemetry,
                     Supplier<LayMonitorWebServer> webServer) {
    this.host = host;
    this.scheduler = scheduler;
    this.async = async;
    this.languageHost = languageHost;
    this.webServer = webServer;
    this.registryHost = new ProxyRegistryHost(host.dataFolder(), startupTasks, this::verbose, this::warn);
    this.samplerHost = new Samplers(samples);
    this.playerStatsHost = new Players(host);
    this.runtimeStatsHost = new Runtime(telemetry);
  }

  ProxyScheduler proxyScheduler() {
    return scheduler;
  }

  @Override
  public PlatformKind kind() {
    return PlatformKind.PROXY;
  }

  @Override
  public String platformName() {
    return host.kind();
  }

  @Override
  public String minecraftVersion() {
    return host.version();
  }

  @Override
  public File dataFolder() {
    return host.dataFolder();
  }

  @Override
  public PlatformScheduler scheduler() {
    return scheduler;
  }

  @Override
  public ExecutorService asyncExecutor() {
    return async;
  }

  @Override
  public void info(String message) {
    host.logger().info(message);
  }

  @Override
  public void warn(String message) {
    host.logger().warning(message);
  }

  @Override
  public void warn(String message, Throwable failure) {
    host.logger().log(Level.WARNING, message, failure);
  }

  @Override
  public void verbose(String message) {
    host.logger().fine(message);
  }

  @Override
  public void reportError(String context, Throwable failure) {
    host.logger().log(Level.SEVERE, context, failure);
  }

  @Override
  public Optional<CapabilityRefusal> unavailable(PlatformCapability capability) {
    return Optional.of(CapabilityRefusal.unsupported(capability, host.kind()));
  }

  @Override
  public boolean dispatchConsoleCommand(String command) {
    return host.dispatchConsoleCommand(command.startsWith("/") ? command.substring(1) : command);
  }

  @Override
  public Optional<LayMonitorWebServer> webServer() {
    return Optional.ofNullable(webServer.get());
  }

  @Override
  public Optional<SamplerHost> samplerHost() {
    return Optional.of(samplerHost);
  }

  @Override
  public Optional<RegistryHost> registryHost() {
    return Optional.of(registryHost);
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
  public Optional<LayMonitorCommandSender> commandSender(Object handle) {
    if (handle instanceof LayMonitorCommandSender sender) {
      return Optional.of(sender);
    }
    return host.sender(handle);
  }

  @Override
  public Optional<CommandHost> commandHost() {
    return Optional.of(CommandHost.NONE);
  }

  @Override
  public Optional<LanguageHost> languageHost() {
    return Optional.of(languageHost);
  }

  private record Samplers(Supplier<SampleController> controller) implements SamplerHost {
    @Override
    public Optional<SampleController> sampleController() {
      return Optional.ofNullable(controller.get());
    }

    @Override
    public void attachSampler(Sampler sampler) {
    }

    @Override
    public void detachSampler(Sampler sampler) {
    }

    @Override
    public void samplerRegistered(Sampler sampler) {
    }

    @Override
    public void samplerUnregistered(String samplerId) {
    }

    @Override
    public void refreshMonitors() {
    }

    @Override
    public AtomicDouble chunkCounter(Object chunkOrBlock, Sampler sampler) {
      return new AtomicDouble();
    }

    @Override
    public Optional<Double> sampleChunk(Object chunk, Sampler sampler) {
      return Optional.empty();
    }
  }

  private record Players(ProxyHost host) implements PlayerStatsHost {
    @Override
    public int onlinePlayerCount() {
      return host.onlinePlayers();
    }

    @Override
    public Map<UUID, Integer> playerPings() {
      return host.playerPings();
    }
  }

  private record Runtime(RuntimeTelemetry telemetry) implements RuntimeStatsHost {
    @Override
    public double laymonitorAsyncTickTimeMs() {
      return 0D;
    }

    @Override
    public double laymonitorSyncTickTimeMs() {
      return telemetry.jobs().getUsage().getAverage();
    }

    @Override
    public double jobOverBudgetMs() {
      return telemetry.jobs().getOverBudget();
    }

    @Override
    public double jobQueuedComputeTimeMs() {
      return telemetry.jobs().getQueuedComputeTime();
    }

    @Override
    public int jobQueueSize() {
      return telemetry.jobs().getQueueSize();
    }

    @Override
    public HostTelemetrySnapshot hostTelemetry() {
      return telemetry.host().snapshot();
    }

    @Override
    public Optional<EventMeasurement> eventMeasurement() {
      return Optional.empty();
    }

    @Override
    public Optional<CostShares> costShares() {
      return Optional.empty();
    }

    @Override
    public OptionalDouble readAndResetFeatureCounter(FeatureCounter counter) {
      return OptionalDouble.empty();
    }
  }
}
