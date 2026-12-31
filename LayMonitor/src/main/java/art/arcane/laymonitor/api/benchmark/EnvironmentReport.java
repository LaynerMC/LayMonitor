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

package art.arcane.laymonitor.api.benchmark;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.content.directorcommand.EnvironmentCommands;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.localization.catalog.EnvironmentMessages;
import art.arcane.volmlib.util.localization.LanguageAudience;
import art.arcane.volmlib.util.plugin.ComponentMessenger;
import art.arcane.volmlib.util.plugin.ComponentText;
import art.arcane.volmlib.util.scheduling.FoliaScheduler;
import art.arcane.volmlib.util.web.MclogsClient;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.net.URI;
import java.util.Objects;

public final class EnvironmentReport {
  private final MclogsClient uploader;

  public EnvironmentReport(MclogsClient uploader) {
    this.uploader = Objects.requireNonNull(uploader, "uploader");
  }

  public void upload(CommandSender sender) {
    LayMonitor plugin = LayMonitor.instance;
    UploadRequest request = new UploadRequest(plugin, sender,
        plugin.getDescription().getVersion(), Bukkit.getVersion());
    if (!FoliaScheduler.runAsync(plugin, () -> publish(request))) {
      LayMonitor.warn("Unable to schedule LayMonitor environment report upload");
      LayMonitorLanguage.send(sender, EnvironmentMessages.UPLOAD_FAILED);
    }
  }

  private void publish(UploadRequest request) {
    try {
      URI url = uploader.publish(EnvironmentCommands.summary(request.version(), request.serverVersion()),
          "VolmitSoftware - LayMonitor - v" + request.version(),
          "LaynerMC/LayMonitor/" + request.version());
      reply(request, () -> sendLink(request.sender(), url));
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      LayMonitor.warn("LayMonitor environment report upload was interrupted", exception);
      reply(request, () -> LayMonitorLanguage.send(request.sender(), EnvironmentMessages.UPLOAD_FAILED));
    } catch (IOException | RuntimeException exception) {
      LayMonitor.warn("Unable to upload LayMonitor environment report to mclo.gs", exception);
      reply(request, () -> LayMonitorLanguage.send(request.sender(), EnvironmentMessages.UPLOAD_FAILED));
    }
  }

  private void reply(UploadRequest request, Runnable delivery) {
    if (!request.plugin().isEnabled()) {
      return;
    }
    Runnable guarded = () -> {
      if (request.plugin().isEnabled()) {
        LanguageAudience.run(request.sender() instanceof Player player ? player.getUniqueId() : null, delivery);
      }
    };
    boolean scheduled = request.sender() instanceof Player player
        ? FoliaScheduler.runEntity(request.plugin(), player, guarded)
        : FoliaScheduler.runGlobal(request.plugin(), guarded);
    if (!scheduled && request.plugin().isEnabled()) {
      LayMonitor.warn("Unable to schedule LayMonitor environment report feedback");
    }
  }

  private void sendLink(CommandSender sender, URI url) {
    Component message = LayMonitorLanguage.component(EnvironmentMessages.UPLOAD_LINK)
        .clickEvent(ClickEvent.openUrl(url.toString()));
    ComponentMessenger.send(sender, ComponentText.component(message));
  }

  private record UploadRequest(LayMonitor plugin, CommandSender sender, String version, String serverVersion) {
  }
}
