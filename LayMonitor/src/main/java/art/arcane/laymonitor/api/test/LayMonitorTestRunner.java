package art.arcane.laymonitor.api.test;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.localization.catalog.TestMessages;
import art.arcane.laymonitor.util.plugin.VolmitSender;
import art.arcane.volmlib.util.localization.MessageArgument;
import art.arcane.volmlib.util.localization.TextKey;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public class LayMonitorTestRunner {
  private final List<LayMonitorSubsystemCheck> syncChecks;
  private final List<LayMonitorAsyncSubsystemCheck> asyncChecks;

  public LayMonitorTestRunner() {
    this.syncChecks = new ArrayList<LayMonitorSubsystemCheck>();
    this.asyncChecks = new ArrayList<LayMonitorAsyncSubsystemCheck>();
  }

  public LayMonitorTestRunner add(LayMonitorSubsystemCheck check) {
    syncChecks.add(check);
    return this;
  }

  public LayMonitorTestRunner addAsync(LayMonitorAsyncSubsystemCheck check) {
    asyncChecks.add(check);
    return this;
  }

  public void run(VolmitSender out, TestReport report, Consumer<TestReport> onComplete) {
    for (LayMonitorSubsystemCheck check : syncChecks) {
      runSync(out, report, check);
    }
    runAsyncChain(out, report, 0, onComplete);
  }

  private void runSync(VolmitSender out, TestReport report, LayMonitorSubsystemCheck check) {
    int before = report.checks().size();
    try {
      check.run(report);
    } catch (Throwable e) {
      report.fail(check.subsystem(), "exception", e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage()));
      LayMonitor.reportError(e);
    }
    emit(out, report, before);
  }

  private void runAsyncChain(VolmitSender out, TestReport report, int index, Consumer<TestReport> onComplete) {
    if (index >= asyncChecks.size()) {
      onComplete.accept(report);
      return;
    }

    LayMonitorAsyncSubsystemCheck check = asyncChecks.get(index);
    int before = report.checks().size();
    AtomicBoolean advanced = new AtomicBoolean(false);
    Runnable next = () -> {
      if (!advanced.compareAndSet(false, true)) {
        return;
      }
      emit(out, report, before);
      runAsyncChain(out, report, index + 1, onComplete);
    };

    try {
      check.run(report, next);
    } catch (Throwable e) {
      report.fail(check.subsystem(), "exception", e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage()));
      LayMonitor.reportError(e);
      next.run();
    }
  }

  private void emit(VolmitSender out, TestReport report, int fromIndex) {
    List<TestCheck> checks = report.checks();
    for (int i = fromIndex; i < checks.size(); i++) {
      TestCheck check = checks.get(i);
      LayMonitorLanguage.send(
          out,
          resultKey(check.status()),
          MessageArgument.untrusted("subsystem", TestMessages.subsystemLabel(check.subsystem())),
          MessageArgument.untrusted("name", TestMessages.nameLabel(check.name())),
          MessageArgument.untrusted("detail", check.detail())
      );
    }
  }

  private TextKey resultKey(TestStatus status) {
    return switch (status) {
      case PASS -> TestMessages.RESULT_PASS;
      case FAIL -> TestMessages.RESULT_FAIL;
      case WARN -> TestMessages.RESULT_WARN;
      case SKIP -> TestMessages.RESULT_SKIP;
      case INFO -> TestMessages.RESULT_INFO;
    };
  }
}
