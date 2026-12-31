package art.arcane.laymonitor.platform.bukkit.command;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.content.directorcommand.BridgeCommands;
import art.arcane.laymonitor.util.plugin.VolmitSender;

public final class BukkitCommandBridge {

    public void status(VolmitSender sender) {
        BridgeCommands.status(sender, LayMonitor.bridgeRegistry().snapshotHealth());
    }
}
