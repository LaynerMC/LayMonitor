/*
 *  Copyright (c) 2016-2025 Arcane Arts (Volmit Software)
 *
 *  This program is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  This program is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 */

package art.arcane.laymonitor.content.tweak;

import art.arcane.laymonitor.api.tweak.LayMonitorTweak;
import art.arcane.laymonitor.platform.LayMonitorPlatform;
import art.arcane.laymonitor.platform.LayMonitorPlatforms;
import art.arcane.laymonitor.platform.WorldHost;
import art.arcane.laymonitor.util.common.scheduling.J;

import java.util.Locale;

/**
 * Slows an empty server through its own tick clock (the vanilla {@code tick rate} command) instead of blocking the
 * server thread. A blocked tick never advances the server's scheduled tick time, and vanilla only catches that clock up
 * once per fifteen scheduled seconds, so blocking for a second per tick reaches {@code max-tick-time} within a minute
 * and the watchdog kills the server. A slower tick rate keeps every tick on schedule, so no watchdog ever fires.
 */
@art.arcane.laymonitor.util.project.config.ConfigDescription("Configuration for Server Hibernator tweak. Experimental empty-server hibernation mode that lowers the tick rate while no players are online.")
public class TweakServerHibernator extends LayMonitorTweak {
  public static final String ID = "server-hibernator";
  static final float NORMAL_TICK_RATE = 20f;
  static final float SLOWEST_TICK_RATE = 1f;
  private transient boolean hibernating;
  private transient int taskId = -1;
  @art.arcane.laymonitor.util.project.config.ConfigDoc(value = "Safety gate for the experimental server hibernation path.", impact = "Keep this false unless you explicitly want LayMonitor to slow ticks while the server is empty.")
  private boolean imACloudServerEnableMe = false;
  @art.arcane.laymonitor.util.project.config.ConfigDoc(value = "Seconds between ticks while the server hibernates, at most 1.", impact = "Higher values slow the server more; the server cannot tick slower than once per second.")
  private double secondsPerTick = 1.0;

  public TweakServerHibernator() {
    super(ID);
  }

  @Override
  public void onActivate() {
    LayMonitorPlatform platform = LayMonitorPlatforms.get();
    if (!imACloudServerEnableMe) {
      platform.verbose("LayMonitor Server Hibernator Disabled. Enable imACloudServerEnableMe in the config, if you know what you are doing.");
      return;
    }
    if (!hasTickRateCommand(platform.minecraftVersion())) {
      platform.warn("Server hibernator needs the tick rate command (Minecraft 1.20.3 or newer); it stays off on " + platform.minecraftVersion() + ".");
      return;
    }
    WorldHost worlds = platform.worldHost().orElse(null);
    if (worlds == null) {
      return;
    }
    taskId = J.sr(() -> pulse(platform, worlds.onlinePlayerCount()), 1);
  }

  void pulse(LayMonitorPlatform platform, int onlinePlayers) {
    if (onlinePlayers == 0 && !hibernating) {
      platform.dispatchConsoleCommand("save-all");
      if (!platform.dispatchConsoleCommand(tickRateCommand(hibernationTickRate(secondsPerTick)))) {
        platform.warn("Server hibernator could not change the tick rate; it stays off.");
        stopTask();
        return;
      }
      hibernating = true;
      platform.info("LayMonitor Engaged Catatonic Sleep.");
    } else if (onlinePlayers > 0 && hibernating) {
      wake(platform);
    }
  }

  @Override
  public void onDeactivate() {
    if (!imACloudServerEnableMe) {
      LayMonitorPlatforms.get().verbose("LayMonitor Server Hibernator Disabled. Enable imACloudServerEnableMe in the config, if you know what you are doing.");
      return;
    }
    stopTask();
    if (hibernating) {
      wake(LayMonitorPlatforms.get());
    }
  }

  private void wake(LayMonitorPlatform platform) {
    platform.dispatchConsoleCommand(tickRateCommand(NORMAL_TICK_RATE));
    hibernating = false;
    platform.info("LayMonitor Disengaged Catatonic Sleep, Waking Up.");
  }

  private void stopTask() {
    if (taskId != -1) {
      J.csr(taskId);
      taskId = -1;
    }
  }

  static float hibernationTickRate(double secondsPerTick) {
    if (!(secondsPerTick > 0)) {
      return NORMAL_TICK_RATE;
    }
    double rate = 1.0 / secondsPerTick;
    return (float) Math.max(SLOWEST_TICK_RATE, Math.min(NORMAL_TICK_RATE, rate));
  }

  static String tickRateCommand(float rate) {
    return String.format(Locale.ROOT, "tick rate %.2f", rate);
  }

  /** The vanilla {@code tick} command arrived in 1.20.3; versions numbered by year (26.x) all carry it. */
  static boolean hasTickRateCommand(String version) {
    if (version == null) {
      return false;
    }
    String[] parts = version.trim().split("[.\\-]");
    int major = number(parts, 0);
    int minor = number(parts, 1);
    int patch = number(parts, 2);
    if (major != 1) {
      return major > 1;
    }
    return minor > 20 || (minor == 20 && patch >= 3);
  }

  private static int number(String[] parts, int index) {
    if (index >= parts.length) {
      return 0;
    }
    String digits = parts[index].replaceAll("[^0-9].*$", "");
    if (digits.isEmpty()) {
      return 0;
    }
    try {
      return Integer.parseInt(digits);
    } catch (NumberFormatException ex) {
      return 0;
    }
  }
}
