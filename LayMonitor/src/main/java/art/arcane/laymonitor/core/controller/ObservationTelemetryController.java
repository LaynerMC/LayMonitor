package art.arcane.laymonitor.core.controller;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.core.telemetry.ObservationTelemetry;
import art.arcane.laymonitor.util.plugin.IController;

public final class ObservationTelemetryController implements IController {
  private transient final ObservationTelemetry telemetry = new ObservationTelemetry();

  @Override
  public String getId() {
    return "observation-telemetry";
  }

  @Override
  public String getName() {
    return "Observation Telemetry";
  }

  @Override
  public void start() {
    telemetry.start();
  }

  @Override
  public void postStart() {
    telemetry.register(LayMonitor.controller(SampleController.class));
  }

  @Override
  public void stop() {
    telemetry.stop(LayMonitor.controller(SampleController.class));
  }
}
