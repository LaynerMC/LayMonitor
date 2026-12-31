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

package art.arcane.laymonitor.content.directorcommand;

import art.arcane.laymonitor.platform.CommandTargets;
import art.arcane.laymonitor.util.director.DirectorExecutor;
import art.arcane.laymonitor.util.director.HostCommand;
import art.arcane.laymonitor.util.director.handlers.LayMonitorRendererHandler;
import art.arcane.volmlib.util.director.DirectorOrigin;
import art.arcane.volmlib.util.director.annotations.Director;
import art.arcane.volmlib.util.director.annotations.Param;

@Director(
    name = "laymonitor",
    aliases = {"re"},
    origin = DirectorOrigin.BOTH,
    description = "The root LayMonitor command",
    descriptionKey = "command.description.root"
)
public class CommandLayMonitor implements DirectorExecutor {
  private CommandConfig config;
  private CommandDistance distance;
  private CommandAction action;
  private CommandFeature feature;
  private CommandTweak tweak;
  private CommandChunk chunk;
  private CommandEnvironment environment;
  private CommandBenchmark benchmark;
  private CommandDebug debug;
  private CommandDev dev;
  private CommandIntegration integration;
  private CommandPluginApi pluginApi;
  private CommandBridge bridge;
  private CommandTest test;
  private CommandWeb web;
  private CommandNetwork network;
  private CommandProfiler profiler;
  private CommandSnapshot snapshot;
  private CommandClient client;

  @Director(
      name = "language",
      aliases = {"languages"},
      description = "Choose your language or the server language",
      descriptionKey = "command.description.language"
  )
  @HostCommand("language")
  public void language() {
    host().openLanguage(sender());
  }

  @Director(
      name = "monitor",
      aliases = {"m", "mon"},
      description = "Monitor the server via action bar",
      descriptionKey = "command.description.monitor",
      origin = DirectorOrigin.PLAYER
  )
  @HostCommand("monitor")
  public void monitor() {
    host().monitor(sender());
  }

  @Director(
      name = "map",
      description = "Open or select a LayMonitor map renderer",
      descriptionKey = "command.description.map",
      origin = DirectorOrigin.PLAYER
  )
  @HostCommand("map")
  public void map(
      @Param(
          name = "renderer",
          description = "The map renderer to open",
          descriptionKey = "command.parameter.map.renderer",
          defaultValue = "unknown",
          customHandler = LayMonitorRendererHandler.class
      ) CommandTargets.LayMonitorRenderer renderer
  ) {
    host().map(sender(), renderer == null ? "unknown" : renderer.getId());
  }

  @Director(
      name = "monitoring-only",
      aliases = {"monitor-only", "monitoring-mode", "mo"},
      description = "Toggle monitoring-only mode without changing configuration",
      descriptionKey = "command.description.monitoring_only"
  )
  @HostCommand("monitoringOnly")
  public void monitoringOnly() {
    host().monitoringOnly(sender());
  }
}
