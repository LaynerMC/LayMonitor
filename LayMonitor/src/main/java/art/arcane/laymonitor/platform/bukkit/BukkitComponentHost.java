package art.arcane.laymonitor.platform.bukkit;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.feature.Feature;
import art.arcane.laymonitor.api.feature.LayMonitorTickedFeature;
import art.arcane.laymonitor.api.tweak.LayMonitorTickedTweak;
import art.arcane.laymonitor.api.tweak.Tweak;
import art.arcane.laymonitor.core.controller.IntegrationController;
import art.arcane.laymonitor.core.controller.JobController;
import art.arcane.laymonitor.core.controller.WebController;
import art.arcane.laymonitor.core.integration.IntegrationCapabilitySupport;
import art.arcane.laymonitor.model.LayMonitorConfiguration;
import art.arcane.laymonitor.platform.ComponentHost;
import art.arcane.laymonitor.platform.Subscription;
import art.arcane.laymonitor.util.common.scheduling.TickedObject;
import org.bukkit.event.Listener;

final class BukkitComponentHost implements ComponentHost {
  @Override
  public Subscription schedule(Object owner, String id, long intervalMs, Runnable tick) {
    TickedObject ticked;
    if (owner instanceof Feature feature && feature.getTickInterval() == intervalMs) {
      ticked = new LayMonitorTickedFeature(feature);
    } else if (owner instanceof Tweak tweak && tweak.getTickInterval() == intervalMs) {
      ticked = new LayMonitorTickedTweak(tweak);
    } else {
      ticked = new TickedObject("laymonitor", id, intervalMs) {
        @Override
        public void onTick() {
          tick.run();
        }
      };
    }
    return ticked::unregister;
  }

  @Override
  public void attach(Object component) {
    if (component instanceof Listener listener && LayMonitor.instance != null) {
      LayMonitor.instance.registerListener(listener);
    }
  }

  @Override
  public void detach(Object component) {
    if (component instanceof Listener listener && LayMonitor.instance != null) {
      LayMonitor.instance.unregisterListener(listener);
    }
  }

  @Override
  public boolean isEnabled() {
    return LayMonitor.instance != null && LayMonitor.instance.isEnabled();
  }

  @Override
  public boolean isRunning() {
    return LayMonitor.instance != null && LayMonitor.instance.isEnabled() && LayMonitor.instance.isReady();
  }

  @Override
  public boolean isMonitoringOnly() {
    return LayMonitor.instance != null && LayMonitor.instance.isMonitoringOnly();
  }

  @Override
  public boolean integrationSecretsEnabled() {
    return LayMonitorConfiguration.get().isIntegrationSecretsEnabled();
  }

  @Override
  public boolean hasCapability(String capability) {
    return IntegrationCapabilitySupport.hasCapability(LayMonitor.controller(IntegrationController.class), capability);
  }

  @Override
  public boolean isIntegrationInstalled(String capability) {
    return IntegrationCapabilitySupport.isPluginInstalled(capability);
  }

  @Override
  public boolean applyConfigValue(String path, Object value) {
    return WebController.applyConfigValueOnServerThread(path, value);
  }

  @Override
  public double maxComputeTimeMs() {
    JobController controller = LayMonitor.controller(JobController.class);
    return controller == null ? 1D : controller.getMaxComputeTime();
  }
}
