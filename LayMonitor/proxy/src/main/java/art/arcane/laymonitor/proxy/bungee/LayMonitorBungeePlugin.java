package art.arcane.laymonitor.proxy.bungee;

import art.arcane.laymonitor.proxy.ProxyLibraries;
import net.md_5.bungee.api.plugin.Plugin;

import java.util.logging.Level;

/** BungeeCord entry point. Loads LayMonitor's libraries, then runs LayMonitor for the proxy and every server behind it. */
public final class LayMonitorBungeePlugin extends Plugin {
  private BungeeLayMonitor laymonitor;

  @Override
  public void onEnable() {
    try {
      ProxyLibraries.load(getDataFolder().toPath(), null, getLogger());
      laymonitor = new BungeeLayMonitor(this);
      laymonitor.start();
    } catch (RuntimeException | LinkageError failure) {
      getLogger().log(Level.SEVERE, "LayMonitor could not start on BungeeCord", failure);
    }
  }

  @Override
  public void onDisable() {
    if (laymonitor != null) {
      laymonitor.stop();
      laymonitor = null;
    }
  }
}
