package art.arcane.laymonitor.content.sampler;

import art.arcane.laymonitor.platform.SamplerEventCounters;
import art.arcane.laymonitor.api.sampler.LayMonitorCachedRateSampler;
import art.arcane.volmlib.util.format.Form;

public class SamplerSpawnerSpawns extends LayMonitorCachedRateSampler {
  public static final String ID = "spawner-spawns";

  public SamplerSpawnerSpawns() {
    super(ID, 1000);
    countWhileRunning(SamplerEventCounters.Counter.SPAWNER_SPAWN, (subject, amount) -> increment());
  }

  @Override
  public String getIcon() {
    return "minecraft:spawner";
  }



  @Override
  public String formattedValue(double t) {
    return Form.f(t, 1);
  }

  @Override
  public String formattedSuffix(double t) {
    return "/s";
  }
}
