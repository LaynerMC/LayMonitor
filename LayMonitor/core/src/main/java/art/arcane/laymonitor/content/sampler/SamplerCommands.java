package art.arcane.laymonitor.content.sampler;

import art.arcane.laymonitor.platform.SamplerEventCounters;
import art.arcane.laymonitor.api.sampler.LayMonitorCachedRateSampler;
import art.arcane.volmlib.util.format.Form;

public class SamplerCommands extends LayMonitorCachedRateSampler {
  public static final String ID = "commands";

  public SamplerCommands() {
    super(ID, 1000);
    countWhileRunning(SamplerEventCounters.Counter.COMMAND, (subject, amount) -> increment());
  }

  @Override
  public String getIcon() {
    return "minecraft:command_block";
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
