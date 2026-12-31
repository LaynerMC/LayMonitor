package art.arcane.laymonitor.proxy;

import art.arcane.laymonitor.api.web.HistoryWebMetricsSource;
import art.arcane.laymonitor.api.web.MetricsSerializer;
import art.arcane.laymonitor.api.web.LayMonitorWebServer;
import art.arcane.laymonitor.api.web.WebConfigWatcher;
import art.arcane.laymonitor.api.web.network.NetworkHub;
import art.arcane.laymonitor.core.controller.SampleController;
import art.arcane.laymonitor.core.telemetry.RuntimeTelemetry;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.platform.LayMonitorCommandSender;
import art.arcane.laymonitor.platform.LayMonitorPlatforms;
import art.arcane.laymonitor.util.director.LayMonitorDirector;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;

/**
 * LayMonitor on Velocity or BungeeCord. Start binds the proxy platform, runs the samplers that need no world (JVM, host,
 * players), starts the network hub and LayMonitor Web. The entry points forward {@code /laymonitor} here.
 */
public final class ProxyRuntime {
  public static final List<String> COMMAND_LABELS = List.of("laymonitor", "re");
  public static final String PERMISSION = "laymonitor.use";
  private final ProxyHost host;
  private final LayMonitorDirector director = new LayMonitorDirector();
  private volatile Running running;

  private record Running(ProxyLayMonitorPlatform platform, ScheduledExecutorService main, ExecutorService async, SampleController samples,
                         RuntimeTelemetry telemetry, NetworkHub network, LayMonitorWebServer web, WebConfigWatcher webConfig) {
  }

  public ProxyRuntime(ProxyHost host) {
    this.host = Objects.requireNonNull(host, "host");
  }

  public void start() {
    if (running != null) {
      throw new IllegalStateException("LayMonitor is already running");
    }
    File dataFolder = host.dataFolder();
    if (!dataFolder.isDirectory() && !dataFolder.mkdirs()) {
      host.logger().severe("LayMonitor could not create " + dataFolder + " and did not start");
      return;
    }
    ScheduledExecutorService main = Executors.newSingleThreadScheduledExecutor(threads("LayMonitor Main"));
    ExecutorService async = Executors.newCachedThreadPool(threads("LayMonitor Async"));
    List<Runnable> startupTasks = new ArrayList<>();
    SampleController samples = new SampleController();
    RuntimeTelemetry telemetry = new RuntimeTelemetry(dataFolder);
    ProxyLanguageHost languageHost = new ProxyLanguageHost(dataFolder, host.logger());
    HistoryWebMetricsSource metrics = new HistoryWebMetricsSource(() -> samples, telemetry::history, new MetricsSerializer());
    NetworkHub network = new NetworkHub(host);
    LayMonitorWebServer[] web = new LayMonitorWebServer[1];
    ProxyLayMonitorPlatform platform = new ProxyLayMonitorPlatform(host, new ProxyScheduler(main, async, telemetry.jobs()), async, languageHost,
        startupTasks, () -> samples, telemetry, () -> web[0]);
    LayMonitorPlatforms.bind(platform);
    try {
      languageHost.load();
    } catch (IOException failure) {
      LayMonitorPlatforms.unbind();
      main.shutdownNow();
      async.shutdownNow();
      host.logger().log(Level.SEVERE, "LayMonitor could not read laymonitor.toml and did not start", failure);
      return;
    }
    ProxyWebHost webHost = new ProxyWebHost(host, metrics, network);
    web[0] = new LayMonitorWebServer(webHost);
    WebConfigWatcher webConfig = new WebConfigWatcher(new File(dataFolder, "web.toml"), webHost, web[0]);
    running = new Running(platform, main, async, samples, telemetry, network, web[0], webConfig);
    try {
      LayMonitorLanguage.initialize();
      telemetry.startJobs();
      samples.start();
      for (Runnable task : startupTasks) {
        task.run();
      }
      startupTasks.clear();
      samples.postStart();
      telemetry.start(samples);
      network.start();
      platform.proxyScheduler().markReady();
      web[0].start();
      web[0].postStart();
      webConfig.start();
    } catch (RuntimeException failure) {
      host.logger().log(Level.SEVERE, "LayMonitor failed to start on " + host.kind(), failure);
      stop();
      return;
    }
    host.logger().info("LayMonitor started on " + host.kind() + " " + host.version() + " with " + samples.getSamplers().size()
        + " samplers, watching " + host.servers().size() + " servers; configuration in " + dataFolder);
  }

  public void stop() {
    Running active = running;
    running = null;
    if (active == null) {
      return;
    }
    active.platform().proxyScheduler().deactivate();
    active.webConfig().stop();
    try {
      active.web().stop();
    } catch (RuntimeException failure) {
      host.logger().log(Level.WARNING, "LayMonitor Web did not stop cleanly", failure);
    }
    active.network().stop();
    try {
      active.telemetry().stop(active.samples());
    } catch (RuntimeException failure) {
      host.logger().log(Level.WARNING, "LayMonitor telemetry did not stop cleanly", failure);
    }
    try {
      active.samples().stop();
    } catch (RuntimeException failure) {
      host.logger().log(Level.WARNING, "Samplers did not stop cleanly", failure);
    }
    LayMonitorLanguage.close();
    active.main().shutdownNow();
    active.async().shutdownNow();
    try {
      active.async().awaitTermination(5, TimeUnit.SECONDS);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
    }
    LayMonitorPlatforms.unbind();
  }

  public boolean isRunning() {
    return running != null;
  }

  /** Runs {@code /<label> <args>} off the proxy's command thread, on LayMonitor's main thread. */
  public void execute(LayMonitorCommandSender sender, String label, String[] args) {
    Running active = running;
    if (active == null) {
      sender.sendMessage("LayMonitor is not running on this proxy.");
      return;
    }
    active.main().execute(() -> director.execute(sender, label, args));
  }

  public List<String> complete(LayMonitorCommandSender sender, String label, String[] args) {
    if (running == null) {
      return List.of();
    }
    return director.complete(sender, label, args);
  }

  private static ThreadFactory threads(String name) {
    AtomicInteger sequence = new AtomicInteger();
    return (Runnable task) -> {
      Thread thread = new Thread(task, name + " " + sequence.incrementAndGet());
      thread.setDaemon(true);
      return thread;
    };
  }
}
