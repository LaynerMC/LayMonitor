package art.arcane.laymonitor.core.controller;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.core.telemetry.RuntimeDiagnostics;
import art.arcane.laymonitor.util.common.scheduling.TickedObject;
import art.arcane.laymonitor.util.common.scheduling.Ticker;
import art.arcane.laymonitor.util.plugin.IController;

public final class RuntimeDiagnosticsController extends TickedObject implements IController {
  private transient final RuntimeDiagnostics diagnostics = new RuntimeDiagnostics(() -> {
    Ticker ticker = LayMonitor.instance.getTicker();
    return ticker == null ? null : ticker.diagnostics();
  }, () -> LayMonitor.controller(HistoryController.class));

  public RuntimeDiagnosticsController() {
    super("laymonitor", "runtime-diagnostics", 1_000L);
  }

  @Override
  public String getName() {
    return "Runtime Diagnostics";
  }

  @Override
  public void start() {
    diagnostics.start();
  }

  @Override
  public void postStart() {
    SampleController controller = LayMonitor.controller(SampleController.class);
    if (controller != null) {
      diagnostics.register(controller);
    }
  }

  @Override
  public void stop() {
    diagnostics.stop(LayMonitor.controller(SampleController.class));
  }

  @Override
  public void onTick() {
    diagnostics.tick(LayMonitor.controller(SampleController.class));
  }
}
