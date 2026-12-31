package art.arcane.laymonitor.api.test;

public interface LayMonitorAsyncSubsystemCheck {
  String subsystem();

  void run(TestReport report, Runnable onDone);
}
