package art.arcane.laymonitor.platform.bukkit.command;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.test.LayMonitorTestRunner;
import art.arcane.laymonitor.api.test.TestReport;
import art.arcane.laymonitor.api.test.TestReportWriter;
import art.arcane.laymonitor.api.test.TestStatus;
import art.arcane.laymonitor.api.test.checks.ActionSuiteCheck;
import art.arcane.laymonitor.api.test.checks.BridgeCheck;
import art.arcane.laymonitor.api.test.checks.ErrorScanCheck;
import art.arcane.laymonitor.api.test.checks.FeatureLifecycleCheck;
import art.arcane.laymonitor.api.test.checks.MapsFrameWallCheck;
import art.arcane.laymonitor.api.test.checks.MapsRenderingCheck;
import art.arcane.laymonitor.api.test.checks.MonitoringCheck;
import art.arcane.laymonitor.api.test.load.LoadTest;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.localization.catalog.CommandMessages;
import art.arcane.laymonitor.util.common.scheduling.J;
import art.arcane.laymonitor.platform.bukkit.BukkitCommandSender;
import art.arcane.laymonitor.util.plugin.VolmitSender;
import art.arcane.volmlib.util.localization.MessageArgument;
import org.bukkit.Bukkit;
import org.bukkit.World;

import java.nio.file.Path;

public final class BukkitCommandTest {

  public void run(VolmitSender sender, boolean full, boolean json) {
    VolmitSender out = sender;
    String platform = Bukkit.getName();
    String mcVersion = Bukkit.getBukkitVersion();
    boolean folia = J.isFoliaThreading();
    TestReport report = new TestReport(platform, mcVersion, folia, full, System.currentTimeMillis());

    LayMonitorLanguage.sendPrefixed(
        out,
        CommandMessages.TEST_RUN_START,
        MessageArgument.untrusted("platform", platform),
        MessageArgument.untrusted("minecraft", mcVersion),
        MessageArgument.untrusted(
            "threading",
            LayMonitorLanguage.plain(folia ? CommandMessages.TEST_THREADING_FOLIA : CommandMessages.TEST_THREADING_STANDARD)
        )
    );

    LayMonitorTestRunner runner = new LayMonitorTestRunner()
        .add(new MonitoringCheck())
        .add(new MapsRenderingCheck())
        .addAsync(new FeatureLifecycleCheck())
        .addAsync(new ActionSuiteCheck())
        .addAsync(new MapsFrameWallCheck())
        .addAsync(new BridgeCheck())
        .addAsync(new ErrorScanCheck());

    runner.run(out, report, (TestReport done) -> {
      int pass = done.count(TestStatus.PASS);
      int fail = done.count(TestStatus.FAIL);
      int warn = done.count(TestStatus.WARN);
      int skip = done.count(TestStatus.SKIP);
      String reportPath = LayMonitorLanguage.plain(CommandMessages.TEST_REPORT_NOT_WRITTEN);
      if (json) {
        try {
          Path path = TestReportWriter.write(done, "selftest");
          reportPath = path.toString();
        } catch (Throwable e) {
          LayMonitorLanguage.sendPrefixed(out, CommandMessages.TEST_REPORT_FAILED, MessageArgument.untrusted("reason", String.valueOf(e.getMessage())));
          LayMonitor.reportError(e);
        }
      }
      LayMonitorLanguage.sendPrefixed(
          out,
          done.passed() ? CommandMessages.TEST_SUMMARY_PASS : CommandMessages.TEST_SUMMARY_FAIL,
          MessageArgument.untrusted("pass", pass),
          MessageArgument.untrusted("fail", fail),
          MessageArgument.untrusted("warn", warn),
          MessageArgument.untrusted("skip", skip)
      );
      LayMonitorLanguage.sendPrefixed(out, CommandMessages.TEST_REPORT_PATH, MessageArgument.untrusted("path", reportPath));
    });
  }

  public void loadtest(VolmitSender sender, boolean confirm, int players, int duration) {
    VolmitSender out = sender;
    if (!confirm) {
      LayMonitorLanguage.sendPrefixed(out, CommandMessages.LOAD_CONFIRM_REQUIRED);
      return;
    }
    if (Bukkit.getWorlds().isEmpty()) {
      LayMonitorLanguage.sendPrefixed(out, CommandMessages.LOAD_NO_WORLDS);
      return;
    }

    World world = Bukkit.getWorlds().get(0);
    String platform = Bukkit.getName();
    String mcVersion = Bukkit.getBukkitVersion();
    boolean folia = J.isFoliaThreading();
    TestReport report = new TestReport(platform, mcVersion, folia, true, System.currentTimeMillis());
    LayMonitorLanguage.sendPrefixed(
        out,
        CommandMessages.LOAD_START,
        MessageArgument.untrusted("platform", platform),
        MessageArgument.untrusted("players", players),
        MessageArgument.untrusted("duration", duration)
    );

    new LoadTest(out, players, duration, world, report, (TestReport done) -> {
      String reportPath = LayMonitorLanguage.plain(CommandMessages.TEST_REPORT_NOT_WRITTEN);
      try {
        Path path = TestReportWriter.write(done, "loadtest");
        reportPath = path.toString();
      } catch (Throwable e) {
        LayMonitorLanguage.sendPrefixed(out, CommandMessages.LOAD_REPORT_FAILED, MessageArgument.untrusted("reason", String.valueOf(e.getMessage())));
        LayMonitor.reportError(e);
      }
      LayMonitorLanguage.sendPrefixed(out, done.passed() ? CommandMessages.LOAD_SUMMARY_PASS : CommandMessages.LOAD_SUMMARY_FAIL);
      LayMonitorLanguage.sendPrefixed(out, CommandMessages.TEST_REPORT_PATH, MessageArgument.untrusted("path", reportPath));
    }).run();
  }
}
