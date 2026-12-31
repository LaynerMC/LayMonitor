package art.arcane.laymonitor.platform.bukkit.command;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.content.directorcommand.ChunkCommands;
import art.arcane.laymonitor.core.controller.ObserverController;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.localization.catalog.CommandMessages;
import art.arcane.laymonitor.model.SampledChunk;
import art.arcane.laymonitor.util.common.scheduling.J;
import art.arcane.laymonitor.platform.bukkit.BukkitCommandSender;
import art.arcane.laymonitor.util.plugin.VolmitSender;
import art.arcane.volmlib.util.scheduling.EntityTeleports;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;

public final class BukkitCommandChunk {
  public void sample(VolmitSender sender) {
    SampledChunk c = LayMonitor.controller(ObserverController.class).getSampled().getChunk(BukkitCommandSender.player(sender).getLocation().getChunk());

    if (c != null) {
      ChunkCommands.sendSamples(sender, c);
    } else {
      LayMonitorLanguage.sendPrefixed(sender, CommandMessages.CHUNK_NOT_SAMPLED);
    }
  }

  public void worst(VolmitSender sender) {
    SampledChunk c = LayMonitor.instance.controller(ObserverController.class).absoluteWorst();

    if (c != null) {
      World world = Bukkit.getWorld(c.getWorldId());
      if (world == null) {
        LayMonitorLanguage.sendPrefixed(sender, CommandMessages.NO_CHUNKS_SAMPLED);
        return;
      }

      int chunkX = c.getChunkX();
      int chunkZ = c.getChunkZ();
      int blockX = (chunkX << 4) + 8;
      int blockZ = (chunkZ << 4) + 8;
      Player p = BukkitCommandSender.player(sender);
      if (!J.runChunk(world, chunkX, chunkZ, () -> {
        Location destination = world.getHighestBlockAt(blockX, blockZ).getLocation().add(0.5D, 1D, 0.5D);
        EntityTeleports.teleport(LayMonitor.instance, p, destination, PlayerTeleportEvent.TeleportCause.PLUGIN).whenComplete((teleported, failure) -> {
          if (failure != null) {
            LayMonitor.reportError(new IllegalStateException("Failed to teleport to worst sampled chunk", failure));
          }
        });
      })) {
        LayMonitor.reportError(new IllegalStateException("Failed to schedule worst sampled chunk destination lookup"));
      }

      ChunkCommands.sendSamples(sender, c);
    } else {
      LayMonitorLanguage.sendPrefixed(sender, CommandMessages.NO_CHUNKS_SAMPLED);
    }
  }
}
