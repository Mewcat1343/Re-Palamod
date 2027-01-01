package net.mew.repalamod.content.corruption;

import net.mew.repalamod.content.machine.MachineMenu;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraftforge.items.IItemHandler;

public class PurificationMenu extends MachineMenu {
    public static final int WIDTH = 226, HEIGHT = 214;

    public static PurificationMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        return new PurificationMenu(id, inventory, clientItems(inventory, pos, PurificationEntity.SLOTS), new SimpleContainerData(PurificationEntity.DATA), pos);
    }

    PurificationMenu(int id, Inventory inventory, PurificationEntity table) {
        this(id, inventory, table.items, table.data(), table.getBlockPos());
    }

    private PurificationMenu(int id, Inventory inventory, IItemHandler items, ContainerData data, BlockPos pos) {
        super(MachineRegistry.PURIFICATION_MENU.get(), id, items, data, pos);
        for (int slot = 0; slot < PurificationEntity.SLOTS; slot++) input(slot, 87 + slot * 18, 92);
        inventory(inventory, 33, 126, 184);
    }

    /** The size of the corrupted land, or -1 when none is near enough. */
    public int radius() {
        return data.get(PurificationEntity.RADIUS);
    }

    public int purity() {
        return data.get(PurificationEntity.PURITY);
    }

    public int fight() {
        return data.get(PurificationEntity.FIGHT);
    }

    public int pace() {
        return data.get(PurificationEntity.PULSE);
    }

    public int edge() {
        return data.get(PurificationEntity.EDGE);
    }
}
