package net.mew.repalamod.content.golem;

import net.mew.repalamod.content.machine.MachineMenu;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.items.IItemHandler;

public class FoodMachineMenu extends MachineMenu {
    public static final int WIDTH = 356, HEIGHT = 262;

    public static FoodMachineMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        return new FoodMachineMenu(id, inventory, clientItems(inventory, pos, FoodMachineEntity.SLOTS), new SimpleContainerData(2), pos);
    }

    FoodMachineMenu(int id, Inventory inventory, FoodMachineEntity machine) {
        this(id, inventory, machine.items, machine.data(), machine.getBlockPos());
    }

    private FoodMachineMenu(int id, Inventory inventory, IItemHandler items, ContainerData data, BlockPos pos) {
        super(MachineRegistry.FOOD_MACHINE_MENU.get(), id, items, data, pos);
        input(FoodMachineEntity.LAVA, at(455), at(320));
        input(FoodMachineEntity.FIBRE, at(638), at(320));
        input(FoodMachineEntity.MINERAL, at(760), at(320));
        input(FoodMachineEntity.PROTEIN, at(884), at(320));
        for (int i = 0; i < 4; i++) output(FoodMachineEntity.OUTPUT + i, at(455 + i % 2 * 61), at(434 + i / 2 * 61));
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, 9 + row * 9 + column, at(455 + column * 61), at(590 + row * 61)));
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, at(455 + column * 61), at(784)));
    }

    /** From a case of the picture, 1257 pixels wide, to an item in the middle of it. */
    private static int at(int pixel) {
        return Math.round((pixel + 25) * WIDTH / 1257.0F) - 8;
    }

    public float lava() {
        return data.get(0) / (float) FoodMachineEntity.TANK;
    }

    /** From 0 to 1 while it cooks. */
    public float fire() {
        return data.get(1) == 0 ? 0 : 1 - data.get(1) / (float) FoodMachineEntity.COOKING;
    }
}
