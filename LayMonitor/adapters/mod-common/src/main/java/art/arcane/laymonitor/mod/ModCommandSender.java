package art.arcane.laymonitor.mod;

import art.arcane.laymonitor.platform.LayMonitorCommandSender;
import art.arcane.laymonitor.platform.LayMonitorPlayer;
import art.arcane.volmlib.util.plugin.ComponentText;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

import java.util.Objects;
import java.util.Optional;

/** The console or a player running a LayMonitor command. LayMonitor permission nodes resolve through {@link ModPermissions}. */
public record ModCommandSender(CommandSourceStack source) implements LayMonitorCommandSender {
    public ModCommandSender {
        Objects.requireNonNull(source, "source");
    }

    @Override
    public String name() {
        return source.getTextName();
    }

    @Override
    public boolean isPlayer() {
        return source.isPlayer();
    }

    @Override
    public Optional<LayMonitorPlayer> player() {
        ServerPlayer player = source.getPlayer();
        return player == null ? Optional.empty() : Optional.of(new ModLayMonitorPlayer(player));
    }

    @Override
    public boolean hasPermission(String node) {
        return ModPermissions.has(source, node);
    }

    @Override
    public boolean isOp() {
        return VanillaApi.gamemaster(source);
    }

    @Override
    public void send(ComponentText message) {
        source.sendSystemMessage(ModText.component(message));
    }

    @Override
    public void sendMessage(String message) {
        send(ComponentText.section(message));
    }

    @Override
    public Object handle() {
        return source;
    }
}
