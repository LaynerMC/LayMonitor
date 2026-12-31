package art.arcane.laymonitor.api.test.load;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.feature.Feature;
import art.arcane.laymonitor.api.feature.LayMonitorFeature;
import art.arcane.laymonitor.api.test.TestReport;
import art.arcane.laymonitor.api.test.TestStatus;
import art.arcane.laymonitor.core.controller.FeatureController;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.localization.catalog.TestMessages;
import art.arcane.laymonitor.util.common.scheduling.J;
import art.arcane.laymonitor.util.plugin.VolmitSender;
import art.arcane.volmlib.util.localization.MessageArgument;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

public final class LoadTest {
  private final VolmitSender out;
  private final int players;
  private final int durationSeconds;
  private final World world;
  private final TestReport report;
  private final Consumer<TestReport> onComplete;
  private final SyntheticPlayerLoad synthetic;
  private final WorldLoadGenerator worldLoad;
  private final LoadProfile profile;

  private LoadSummary onSummary;
  private LoadSummary offSummary;

  public LoadTest(VolmitSender out, int players, int durationSeconds, World world, TestReport report, Consumer<TestReport> onComplete) {
    this.out = out;
    this.players = players;
    this.durationSeconds = durationSeconds;
    this.world = world;
    this.report = report;
    this.onComplete = onComplete;
    this.synthetic = new SyntheticPlayerLoad();
    this.worldLoad = new WorldLoadGenerator();
    this.profile = LoadProfile.forPlayers(players);
  }

  public void run() {
    LayMonitorLanguage.sendPrefixed(
        out,
        TestMessages.LOAD_PASS_ON,
        MessageArgument.untrusted("players", players),
        MessageArgument.untrusted("seconds", durationSeconds)
    );
    runPass((LoadSummary summaryOn) -> {
      onSummary = summaryOn;
      LayMonitorLanguage.sendPrefixed(
          out,
          TestMessages.LOAD_PASS_OFF,
          MessageArgument.untrusted("seconds", durationSeconds)
      );
      List<Feature> disabled = disableAllFeatures();
      runPass((LoadSummary summaryOff) -> {
        offSummary = summaryOff;
        restoreFeatures(disabled);
        finish();
      });
    });
  }

  private void runPass(Consumer<LoadSummary> onPassDone) {
    Location center = world.getSpawnLocation();
    LoadRecorder recorder = new LoadRecorder(System.currentTimeMillis());
    synthetic.begin(players, world, 256L);
    worldLoad.begin(world, center, profile);
    long passEndMillis = System.currentTimeMillis() + durationSeconds * 1000L;

    try {
      BukkitTask[] taskRef = new BukkitTask[1];
      taskRef[0] = Bukkit.getScheduler().runTaskTimer(LayMonitor.instance, () -> {
        if (System.currentTimeMillis() >= passEndMillis) {
          taskRef[0].cancel();
          endPass(recorder, onPassDone);
          return;
        }
        tickOnce(recorder);
      }, 1L, 1L);
    } catch (Throwable e) {
      driveTick(recorder, passEndMillis, onPassDone);
    }
  }

  private void tickOnce(LoadRecorder recorder) {
    try {
      synthetic.tickMovement();
      worldLoad.tick();
      recorder.sampleTick();
    } catch (Throwable e) {
      LayMonitor.reportError(e);
    }
  }

  private void endPass(LoadRecorder recorder, Consumer<LoadSummary> onPassDone) {
    synthetic.end();
    worldLoad.end();
    onPassDone.accept(recorder.summarize());
  }

  private void driveTick(LoadRecorder recorder, long passEndMillis, Consumer<LoadSummary> onPassDone) {
    if (System.currentTimeMillis() >= passEndMillis) {
      endPass(recorder, onPassDone);
      return;
    }
    J.s(() -> {
      tickOnce(recorder);
      driveTick(recorder, passEndMillis, onPassDone);
    }, 1);
  }

  private List<Feature> disableAllFeatures() {
    FeatureController controller = LayMonitor.controller(FeatureController.class);
    List<Feature> wasEnabled = new ArrayList<Feature>();
    if (controller == null || controller.getFeatures() == null) {
      return wasEnabled;
    }
    for (Feature feature : new ArrayList<Feature>(controller.getFeatures().all())) {
      if (feature != null && feature.isEnabled() && feature instanceof LayMonitorFeature laymonitorFeature) {
        wasEnabled.add(feature);
        laymonitorFeature.setEnabled(false);
      }
    }
    if (controller.getActiveFeatures() != null) {
      for (Feature feature : new ArrayList<Feature>(controller.getActiveFeatures().values())) {
        try {
          controller.deactivateFeature(feature);
        } catch (Throwable e) {
          LayMonitor.reportError(e);
        }
      }
    }
    return wasEnabled;
  }

  private void restoreFeatures(List<Feature> wasEnabled) {
    FeatureController controller = LayMonitor.controller(FeatureController.class);
    if (controller == null) {
      return;
    }
    for (Feature feature : wasEnabled) {
      if (feature instanceof LayMonitorFeature laymonitorFeature) {
        laymonitorFeature.setEnabled(true);
      }
      try {
        controller.activateFeature(feature);
      } catch (Throwable e) {
        LayMonitor.reportError(e);
      }
    }
  }

  private void finish() {
    SloResult slo = SloGate.evaluate(onSummary);
    String breaches = slo.breaches().isEmpty()
        ? LayMonitorLanguage.raw(TestMessages.LOAD_ALL_SLOS_MET)
        : String.join("; ", slo.breaches());
    report.record("loadtest", "slo-gate", slo.passed() ? TestStatus.PASS : TestStatus.FAIL, breaches, new LinkedHashMap<String, Object>(slo.metrics()));
    report.record("loadtest", "laymonitor-on", TestStatus.INFO, passDetail(onSummary), summaryData(onSummary));
    report.record("loadtest", "laymonitor-off-baseline", TestStatus.INFO, passDetail(offSummary), summaryData(offSummary));
    report.record("loadtest", "laymonitor-overhead-delta", TestStatus.INFO, deltaDetail(), deltaData());
    onComplete.accept(report);
  }

  private String passDetail(LoadSummary summary) {
    return LayMonitorLanguage.raw(
        TestMessages.LOAD_PASS_DETAIL,
        MessageArgument.untrusted("avg_mspt", format("%.2f", summary.avgMspt())),
        MessageArgument.untrusted("p95", format("%.2f", summary.p95Mspt())),
        MessageArgument.untrusted("max_tick", format("%.0f", summary.maxTickMs())),
        MessageArgument.untrusted("avg_tps", format("%.2f", summary.avgTps())),
        MessageArgument.untrusted("heap_start", format("%.0f", summary.heapStartMb())),
        MessageArgument.untrusted("heap_end", format("%.0f", summary.heapEndMb())),
        MessageArgument.untrusted("exceptions", summary.laymonitorPathExceptions())
    );
  }

  private String deltaDetail() {
    double dMspt = onSummary.avgMspt() - offSummary.avgMspt();
    double dTps = onSummary.avgTps() - offSummary.avgTps();
    double dHeap = onSummary.heapEndMb() - offSummary.heapEndMb();
    return LayMonitorLanguage.raw(
        TestMessages.LOAD_DELTA_DETAIL,
        MessageArgument.untrusted("delta_mspt", format("%+.2f", dMspt)),
        MessageArgument.untrusted("delta_tps", format("%+.2f", dTps)),
        MessageArgument.untrusted("delta_heap", format("%+.0f", dHeap))
    );
  }

  private String format(String format, double value) {
    return String.format(Locale.ROOT, format, value);
  }

  private Map<String, Object> summaryData(LoadSummary summary) {
    Map<String, Object> data = new LinkedHashMap<String, Object>();
    data.put("samples", summary.samples());
    data.put("avgMspt", summary.avgMspt());
    data.put("p95Mspt", summary.p95Mspt());
    data.put("maxTickMs", summary.maxTickMs());
    data.put("avgTps", summary.avgTps());
    data.put("minTps", summary.minTps());
    data.put("heapStartMb", summary.heapStartMb());
    data.put("heapEndMb", summary.heapEndMb());
    data.put("heapMaxMb", summary.heapMaxMb());
    data.put("heapMonotonicGrowth", summary.heapMonotonicGrowth());
    data.put("oom", summary.oom());
    data.put("laymonitorPathExceptions", summary.laymonitorPathExceptions());
    return data;
  }

  private Map<String, Object> deltaData() {
    Map<String, Object> data = new LinkedHashMap<String, Object>();
    data.put("deltaAvgMspt", onSummary.avgMspt() - offSummary.avgMspt());
    data.put("deltaAvgTps", onSummary.avgTps() - offSummary.avgTps());
    data.put("deltaHeapEndMb", onSummary.heapEndMb() - offSummary.heapEndMb());
    return data;
  }
}
