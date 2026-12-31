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

package art.arcane.laymonitor.util.director.handlers;

import art.arcane.laymonitor.platform.CommandTargets;
import art.arcane.laymonitor.util.director.DirectorHosts;
import art.arcane.laymonitor.util.director.DirectorParameterHandler;
import art.arcane.volmlib.util.collection.KList;
import art.arcane.volmlib.util.director.exceptions.DirectorParsingException;

import java.util.List;
import java.util.Locale;

public class LayMonitorRendererHandler implements DirectorParameterHandler<CommandTargets.LayMonitorRenderer> {
  @Override
  public KList<CommandTargets.LayMonitorRenderer> getPossibilities() {
    KList<CommandTargets.LayMonitorRenderer> options = new KList<>();
    for (String id : DirectorHosts.command().rendererIds()) {
      options.add(new CommandTargets.LayMonitorRenderer(id));
    }
    return options;
  }

  @Override
  public String toString(CommandTargets.LayMonitorRenderer renderer) {
    return renderer.getId();
  }

  @Override
  public CommandTargets.LayMonitorRenderer parse(String in, boolean force) throws DirectorParsingException {
    String wanted = in == null ? "" : in.trim();
    KList<CommandTargets.LayMonitorRenderer> options = getPossibilities();
    CommandTargets.LayMonitorRenderer match = pick(options, wanted);
    if (match == null && wanted.equalsIgnoreCase(getRandomDefault())) {
      return new CommandTargets.LayMonitorRenderer(getRandomDefault());
    }
    if (match == null) {
      throw new DirectorParsingException("Unable to find Renderer \"" + in + "\"");
    }
    return match;
  }

  /**
   * The renderer {@code wanted} names: an exact id, else the one id that starts with it, else the one id that contains
   * it, ignoring case. Null when none or several match.
   */
  static CommandTargets.LayMonitorRenderer pick(List<CommandTargets.LayMonitorRenderer> options, String wanted) {
    String needle = wanted.toLowerCase(Locale.ROOT);
    if (needle.isEmpty()) {
      return null;
    }
    CommandTargets.LayMonitorRenderer prefix = null;
    int prefixes = 0;
    CommandTargets.LayMonitorRenderer partial = null;
    int partials = 0;
    for (CommandTargets.LayMonitorRenderer option : options) {
      String id = option.getId().toLowerCase(Locale.ROOT);
      if (id.equals(needle)) {
        return option;
      }
      if (id.startsWith(needle)) {
        prefix = option;
        prefixes++;
      } else if (id.contains(needle)) {
        partial = option;
        partials++;
      }
    }
    if (prefixes == 1) {
      return prefix;
    }
    return prefixes == 0 && partials == 1 ? partial : null;
  }

  @Override
  public boolean supports(Class<?> type) {
    return type.equals(CommandTargets.LayMonitorRenderer.class);
  }

  @Override
  public String getRandomDefault() {
    return "unknown";
  }
}
