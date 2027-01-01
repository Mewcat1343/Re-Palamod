package net.mew.repalamod.content.cave;

import net.mew.repalamod.content.machine.MachineMenu;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraftforge.items.IItemHandler;

public class GeodeCrusherMenu extends MachineMenu {
    public static final int WIDTH = 444, HEIGHT = 226;

    public static GeodeCrusherMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        return new GeodeCrusherMenu(id, inventory, clientItems(inventory, pos, GeodeCrusherEntity.SLOTS), new SimpleContainerData(3), pos);
    }

    GeodeCrusherMenu(int id, Inventory inventory, GeodeCrusherEntity crusher) {
        this(id, inventory, crusher.items, crusher.data(), crusher.getBlockPos());
    }

    private GeodeCrusherMenu(int id, Inventory inventory, IItemHandler items, ContainerData data, BlockPos pos) {
        super(MachineRegistry.GEODE_CRUSHER_MENU.get(), id, items, data, pos);
        for (int i = 0; i < GeodeCrusherEntity.INPUTS; i++) input(i, 32 + i * 30, 72);
        input(GeodeCrusherEntity.FUEL, 32, 122);
        for (int i = 0; i < GeodeCrusherEntity.OUTPUTS; i++) output(GeodeCrusherEntity.OUTPUT + i, 194 + i % 3 * 18, 62 + i / 3 * 18);
        for (int i = 0; i < 3; i++) input(GeodeCrusherEntity.MODULE + i, 30 + i * 78, 180);
        inventory(inventory, 260, 62, 122);
    }

    public float progress() {
        return data.get(1) == 0 ? 0 : data.get(0) / (float) data.get(1);
    }

    public int time() {
        return data.get(1);
    }

    /** Geodes that the fuel still opens, what is in the slot included. */
    public int geodes() {
        return data.get(2) + slots.get(GeodeCrusherEntity.FUEL).getItem().getCount() * GeodeCrusherEntity.FUEL_WORTH;
    }

    public float fuel() {
        return Math.min(1, data.get(2) / (float) GeodeCrusherEntity.FUEL_WORTH);
    }

    public boolean locked(int output) {
        return output >= 3 && !slots.get(GeodeCrusherEntity.MODULE + 1).hasItem() && !slots.get(GeodeCrusherEntity.OUTPUT + output).hasItem();
    }
}
