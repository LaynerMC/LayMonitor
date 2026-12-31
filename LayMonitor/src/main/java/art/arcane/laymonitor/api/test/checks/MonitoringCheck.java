package art.arcane.laymonitor.api.test.checks;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.sampler.Sampler;
import art.arcane.laymonitor.api.test.LayMonitorSubsystemCheck;
import art.arcane.laymonitor.api.test.TestReport;
import art.arcane.laymonitor.api.test.TestStatus;
import art.arcane.laymonitor.core.controller.SampleController;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.localization.catalog.TestMessages;
import art.arcane.laymonitor.util.project.registry.Registry;
import art.arcane.volmlib.util.localization.MessageArgument;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MonitoringCheck implements LayMonitorSubsystemCheck {
  private static final String SUBSYSTEM = "monitoring";

  @Override
  public String subsystem() {
    return SUBSYSTEM;
  }

  @Override
  public void run(TestReport report) {
    SampleController controller = LayMonitor.controller(SampleController.class);
    if (controller == null) {
      report.skip(SUBSYSTEM, "Sampler finiteness", LayMonitorLanguage.raw(TestMessages.MONITOR_CONTROLLER_UNAVAILABLE));
      return;
    }

    Registry<Sampler> registry = controller.getSamplers();
    if (registry == null) {
      report.skip(SUBSYSTEM, "Sampler finiteness", LayMonitorLanguage.raw(TestMessages.MONITOR_REGISTRY_UNAVAILABLE));
      return;
    }

    Collection<Sampler> samplers = registry.all();
    int total = registry.size();
    if (samplers == null || samplers.isEmpty()) {
      report.warn(SUBSYSTEM, "Sampler finiteness", LayMonitorLanguage.raw(TestMessages.MONITOR_NONE));
      return;
    }

    Map<String, Object> offenders = new LinkedHashMap<String, Object>();
    List<String> offenderIds = new ArrayList<String>();
    List<String> integrationIds = new ArrayList<String>();
    int finiteCount = 0;
    int unreadable = 0;

    for (Sampler sampler : samplers) {
      String id = sampler.getId();
      if (isIntegrationId(id)) {
        integrationIds.add(id);
      }

      double value;
      try {
        value = sampler.sample();
      } catch (Throwable e) {
        unreadable++;
        report.warn(
            SUBSYSTEM,
            "Sampler read [" + id + "]",
            LayMonitorLanguage.raw(
                TestMessages.MONITOR_READ_FAILED,
                MessageArgument.untrusted("reason", summarize(e))
            )
        );
        LayMonitor.reportError(e);
        continue;
      }

      if (Double.isFinite(value)) {
        finiteCount++;
      } else {
        offenderIds.add(id);
        offenders.put(id, value);
      }
    }

    report.record(
        SUBSYSTEM,
        "Integration samplers",
        TestStatus.INFO,
        integrationIds.isEmpty()
            ? LayMonitorLanguage.raw(TestMessages.MONITOR_NO_INTEGRATIONS)
            : LayMonitorLanguage.raw(
                TestMessages.MONITOR_INTEGRATIONS,
                MessageArgument.untrusted("count", integrationIds.size()),
                MessageArgument.untrusted("samplers", String.join(", ", integrationIds))
            ));

    if (!offenders.isEmpty()) {
      report.record(
          SUBSYSTEM,
          "Sampler finiteness",
          TestStatus.FAIL,
          LayMonitorLanguage.raw(
              TestMessages.MONITOR_NONFINITE,
              MessageArgument.untrusted("offenders", offenders.size()),
              MessageArgument.untrusted("total", total),
              MessageArgument.untrusted("samplers", String.join(", ", offenderIds))
          ),
          offenders);
      return;
    }

    report.pass(
        SUBSYSTEM,
        "Sampler finiteness",
        unreadable > 0
            ? LayMonitorLanguage.raw(
                TestMessages.MONITOR_ALL_FINITE_UNREADABLE,
                MessageArgument.untrusted("finite", finiteCount),
                MessageArgument.untrusted("unreadable", unreadable)
            )
            : LayMonitorLanguage.raw(
                TestMessages.MONITOR_ALL_FINITE,
                MessageArgument.untrusted("finite", finiteCount)
            ));
  }

  private boolean isIntegrationId(String id) {
    if (id == null) {
      return false;
    }
    String lower = id.toLowerCase();
    return lower.contains("iris")
        || lower.contains("adapt")
        || lower.contains("wormhole")
        || lower.contains("gloss")
        || lower.contains("hiddenore")
        || lower.contains("biletools");
  }

  private String summarize(Throwable throwable) {
    Throwable root = throwable;
    while (root.getCause() != null && root.getCause() != root) {
      root = root.getCause();
    }
    String message = root.getMessage();
    if (message == null || message.isBlank()) {
      return root.getClass().getSimpleName();
    }
    return root.getClass().getSimpleName() + ": " + message;
  }
}
