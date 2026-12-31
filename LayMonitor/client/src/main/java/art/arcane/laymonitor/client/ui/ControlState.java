package art.arcane.laymonitor.client.ui;

/** Whether a control takes input: it may be disabled, or pending while the server answers. */
public enum ControlState {
  NORMAL,
  DISABLED,
  PENDING
}
