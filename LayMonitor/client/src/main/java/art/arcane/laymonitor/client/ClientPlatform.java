package art.arcane.laymonitor.client;

import art.arcane.laymonitor.client.ui.UiHost;
import art.arcane.laymonitor.client.ui.UiSurfaces;

/** What a loader supplies to {@link LayMonitorClient#init}. */
public interface ClientPlatform {
  UiHost host();

  ClientTransport transport();

  UiSurfaces surfaces();

  /** Registers {@code bind} with the game; called during {@link LayMonitorClient#init}. */
  ClientKey registerKey(ClientKeyBind bind);

  /** "fabric", "forge" or "neoforge". */
  String loader();

  String minecraftVersion();

  void warn(String message);
}
