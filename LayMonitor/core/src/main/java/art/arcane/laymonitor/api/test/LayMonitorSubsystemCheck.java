package art.arcane.laymonitor.api.test;

public interface LayMonitorSubsystemCheck {
  String subsystem();

  void run(TestReport report);
}
