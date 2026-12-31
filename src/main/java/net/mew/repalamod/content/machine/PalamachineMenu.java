package net.mew.repalamod.content.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraftforge.items.IItemHandler;

public class PalamachineMenu extends MachineMenu {
    /** Centre of the circle, and where the middle of each ingredient stands around it: top, left, right, bottom left, bottom right. */
    public static final int WIDTH = 249, HEIGHT = 218, CENTER_X = 124, CENTER_Y = 80, CIRCLE = 74;
    public static final int[][] AROUND = {{0, -34}, {-34, -8}, {34, -8}, {-21, 30}, {21, 30}};

    public static PalamachineMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        return new PalamachineMenu(id, inventory, clientItems(inventory, pos, PalamachineBlockEntity.SLOTS), new SimpleContainerData(1), pos);
    }

    PalamachineMenu(int id, Inventory inventory, IItemHandler items, ContainerData data, BlockPos pos) {
        super(MachineRegistry.PALAMACHINE_MENU.get(), id, items, data, pos);
        for (int i = 0; i < AROUND.length; i++) input(i, CENTER_X + AROUND[i][0] - 8, CENTER_Y + AROUND[i][1] - 8);
        output(PalamachineBlockEntity.OUTPUT, CENTER_X - 8, CENTER_Y - 8);
        inventory(inventory, 44, 126, 185);
    }

    public float progress() {
        return data.get(0) / 100.0F;
    }
}
