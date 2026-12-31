package art.arcane.laymonitor.api.sampler;

import art.arcane.laymonitor.platform.PlayerStatsHost;
import art.arcane.laymonitor.platform.LayMonitorPlatform;
import art.arcane.laymonitor.platform.LayMonitorPlatforms;
import art.arcane.laymonitor.platform.RegistryHost;
import art.arcane.laymonitor.platform.RuntimeStatsHost;
import art.arcane.laymonitor.platform.SamplerHost;
import art.arcane.laymonitor.platform.TickStatsHost;
import art.arcane.laymonitor.platform.WorldStatsHost;
import art.arcane.laymonitor.core.controller.SampleController;

import java.util.Optional;

public final class SamplerHosts {
  private SamplerHosts() {
  }

  public static Optional<SamplerHost> sampler() {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    return platform == null ? Optional.empty() : platform.samplerHost();
  }

  public static Optional<RegistryHost> registry() {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    return platform == null ? Optional.empty() : platform.registryHost();
  }

  public static Optional<TickStatsHost> ticks() {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    return platform == null ? Optional.empty() : platform.tickStatsHost();
  }

  public static Optional<WorldStatsHost> worlds() {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    return platform == null ? Optional.empty() : platform.worldStatsHost();
  }

  public static Optional<PlayerStatsHost> players() {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    return platform == null ? Optional.empty() : platform.playerStatsHost();
  }

  public static Optional<RuntimeStatsHost> runtime() {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    return platform == null ? Optional.empty() : platform.runtimeStatsHost();
  }

  public static SampleController sampleController() {
    return sampler().flatMap(SamplerHost::sampleController).orElse(null);
  }

  public static Sampler sampler(String id) {
    SampleController controller = sampleController();
    return controller == null ? null : controller.getSampler(id);
  }

  public static void verbose(String message) {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    if (platform != null) {
      platform.verbose(message);
    }
  }

  public static void warn(String message) {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    if (platform != null) {
      platform.warn(message);
    }
  }

  public static void warn(String message, Throwable failure) {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    if (platform != null) {
      platform.warn(message, failure);
    }
  }

  public static void info(String message) {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    if (platform != null) {
      platform.info(message);
    }
  }

  public static void reportError(String context, Throwable failure) {
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    if (platform != null) {
      platform.reportError(context, failure);
    }
  }
}
