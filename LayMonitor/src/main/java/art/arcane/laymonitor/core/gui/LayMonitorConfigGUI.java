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
package art.arcane.laymonitor.core.gui;

import art.arcane.laymonitor.client.server.screens.NativeScreens;
import art.arcane.laymonitor.platform.SettingsScreenHost;
import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.api.monitor.configuration.MonitorConfiguration;
import art.arcane.laymonitor.api.sampler.Sampler;
import art.arcane.laymonitor.core.controller.IntegrationController;
import art.arcane.laymonitor.core.integration.IntegrationCapabilitySupport;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

/**
 * LayMonitor's settings menu and monitor editor on Bukkit. The screens and edits live in {@link LayMonitorSettingsMenu} and
 * {@link MonitorConfigMenu}.
 */
public final class LayMonitorConfigGUI {
  private static final SettingsScreenHost HOST = NativeScreens.settings(BukkitSettingsScreenHost.INSTANCE);
  private static final LayMonitorSettingsMenu MENU = new LayMonitorSettingsMenu(new BukkitSettingsSource(), HOST);
  private static final MonitorConfigMenu MONITOR = new MonitorConfigMenu(HOST, LayMonitorConfigGUI::samplerListed);

  private LayMonitorConfigGUI() {
  }

  public static LayMonitorSettingsMenu menu() {
    return MENU;
  }

  public static MonitorConfigMenu monitorMenu() {
    return MONITOR;
  }

  public static void openMonitor(Player player, MonitorConfiguration configuration, Consumer<MonitorConfiguration> saver) {
    if (player != null) {
      MONITOR.open(player.getUniqueId(), configuration, saver);
    }
  }

  public static boolean canConfigure(Player player) {
    return player != null && BukkitSettingsSource.canConfigure(player);
  }

  public static void open(Player player) {
    if (player != null) {
      MENU.open(player.getUniqueId());
    }
  }

  public static boolean applyAndSave(Player actor, String valuePath, Object value) {
    return MENU.applyAndSave(actor == null ? null : actor.getUniqueId(), valuePath, value);
  }

  public static int applyPresetHeadless(String preset) {
    return MENU.applyPresetHeadless(preset);
  }

  private static boolean samplerListed(Sampler sampler) {
    String pluginId = IntegrationCapabilitySupport.integrationPluginFor(LayMonitorGuiTaxonomy.normalizeId(sampler.getId()));
    if (pluginId == null) {
      return true;
    }

    return IntegrationCapabilitySupport.isCapabilityPresent(
        LayMonitor.controller(IntegrationController.class),
        pluginId
    );
  }
}
