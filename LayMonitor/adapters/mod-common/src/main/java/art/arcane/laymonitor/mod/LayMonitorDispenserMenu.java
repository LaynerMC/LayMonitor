package art.arcane.laymonitor.mod;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DispenserMenu;

/** A 3x3 menu that sees each click as a {@link LayMonitorChestMenu.MenuClick}, like {@link LayMonitorChestMenu}. */
abstract class LayMonitorDispenserMenu extends DispenserMenu {
    LayMonitorDispenserMenu(int id, Inventory inventory, Container container) {
        super(id, inventory, container);
    }

    @Override
    public final void clicked(int slot, int button, ContainerInput input, Player player) {
        clicked(slot, button, LayMonitorChestMenu.kind(input), player);
    }

    abstract void clicked(int slot, int button, LayMonitorChestMenu.MenuClick click, Player player);
}
