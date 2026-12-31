package art.arcane.laymonitor.platform.bukkit;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.sampler.Sampler;
import art.arcane.laymonitor.api.rendering.SamplerRenderer;
import art.arcane.laymonitor.core.controller.MapController;
import art.arcane.laymonitor.core.controller.ObserverController;
import art.arcane.laymonitor.core.controller.PlayerController;
import art.arcane.laymonitor.core.controller.SampleController;
import art.arcane.laymonitor.platform.SamplerHost;
import com.google.common.util.concurrent.AtomicDouble;
import org.bukkit.Chunk;
import org.bukkit.block.Block;
import org.bukkit.event.Listener;

import java.util.Optional;

final class BukkitSamplerHost implements SamplerHost {
  @Override
  public Optional<SampleController> sampleController() {
    try {
      return Optional.ofNullable(LayMonitor.controller(SampleController.class));
    } catch (RuntimeException unavailable) {
      return Optional.empty();
    }
  }

  @Override
  public void attachSampler(Sampler sampler) {
    if (sampler instanceof Listener listener && LayMonitor.instance != null) {
      LayMonitor.instance.registerListener(listener);
    }
  }

  @Override
  public void detachSampler(Sampler sampler) {
    SamplerRenderer.forget(sampler);
    if (sampler instanceof Listener listener && LayMonitor.instance != null) {
      LayMonitor.instance.unregisterListener(listener);
    }
  }

  @Override
  public void samplerRegistered(Sampler sampler) {
    MapController mapController = LayMonitor.controller(MapController.class);
    if (mapController != null) {
      mapController.registerRenderer(sampler);
    }
  }

  @Override
  public void samplerUnregistered(String samplerId) {
    MapController mapController = LayMonitor.controller(MapController.class);
    if (mapController != null) {
      mapController.unregisterRenderer(samplerId);
    }
  }

  @Override
  public void refreshMonitors() {
    PlayerController playerController = LayMonitor.controller(PlayerController.class);
    if (playerController != null) {
      playerController.updateMonitors();
    }
  }

  @Override
  public AtomicDouble chunkCounter(Object chunkOrBlock, Sampler sampler) {
    ObserverController observer = LayMonitor.controller(ObserverController.class);
    if (chunkOrBlock instanceof Block block) {
      return observer.get(block, sampler);
    }
    return observer.get((Chunk) chunkOrBlock, sampler);
  }

  @Override
  public Optional<Double> sampleChunk(Object chunk, Sampler sampler) {
    return LayMonitor.controller(ObserverController.class).sample((Chunk) chunk, sampler);
  }
}
