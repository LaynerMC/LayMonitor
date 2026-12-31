package art.arcane.laymonitor.content.directorcommand;

import art.arcane.laymonitor.api.sampler.Sampler;
import art.arcane.laymonitor.api.sampler.SamplerHosts;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.localization.catalog.CommandMessages;
import art.arcane.laymonitor.model.SampledChunk;
import art.arcane.volmlib.util.localization.MessageArgument;
import com.google.common.util.concurrent.AtomicDouble;

import java.util.Map;
import java.util.function.Function;

/**
 * The sampler lines of {@code /laymonitor chunk sample} and {@code /laymonitor chunk worst}.
 */
public final class ChunkCommands {
  private ChunkCommands() {
  }

  public static void sendSamples(Object sender, SampledChunk chunk) {
    sendSamples(sender, chunk, SamplerHosts::sampler);
  }

  static void sendSamples(Object sender, SampledChunk chunk, Function<String, Sampler> samplers) {
    for (Map.Entry<String, AtomicDouble> entry : chunk.getValues().entrySet()) {
      Sampler sampler = samplers.apply(entry.getKey());
      if (sampler == null) {
        continue;
      }
      LayMonitorLanguage.send(sender, CommandMessages.CHUNK_SAMPLE,
          MessageArgument.untrusted("sampler", sampler.getName()),
          MessageArgument.untrusted("value", sampler.format(entry.getValue().get())));
    }
  }
}
