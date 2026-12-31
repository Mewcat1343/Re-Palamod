package net.mew.repalamod.content.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraftforge.items.IItemHandler;

import org.jetbrains.annotations.Nullable;

public class CrusherMenu extends MachineMenu {
    public static final int WIDTH = 249, HEIGHT = 236;
    public static final int FUEL_X = 24, INPUT_X = 81, OUTPUT_X = 208, LINES_X = 106, LINES_Y = 53, LINE_WIDTH = 96, LINE_HEIGHT = 20;
    @Nullable
    private final CrusherBlockEntity crusher;

    public static CrusherMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        return new CrusherMenu(id, inventory, clientItems(inventory, pos, CrusherBlockEntity.SLOTS), new SimpleContainerData(CrusherBlockEntity.DATA), pos, null);
    }

    CrusherMenu(int id, Inventory inventory, CrusherBlockEntity crusher) {
        this(id, inventory, crusher.items, crusher.data(), crusher.getBlockPos(), crusher);
    }

    private CrusherMenu(int id, Inventory inventory, IItemHandler items, ContainerData data, BlockPos pos, @Nullable CrusherBlockEntity crusher) {
        super(MachineRegistry.CRUSHER_MENU.get(), id, items, data, pos);
        this.crusher = crusher;
        input(CrusherBlockEntity.INPUT, INPUT_X, 84);
        input(CrusherBlockEntity.FUEL, FUEL_X + 13, 112);
        output(CrusherBlockEntity.OUTPUT, OUTPUT_X, 84);
        inventory(inventory, 45, 145, 204);
    }

    /** The screen sends the line that was clicked. */
    @Override
    public boolean clickMenuButton(Player player, int line) {
        if (crusher == null || line < 0 || line >= CrusherBlockEntity.Line.VALUES.length) return false;
        crusher.choose(line);
        return true;
    }

    /** Fruits that can still be crushed with the coal of this line. */
    public int fuel(int line) {
        return data.get(CrusherBlockEntity.FUEL_DATA + line);
    }

    public float progress(int line) {
        return data.get(CrusherBlockEntity.FRUIT_DATA + line) / (float) CrusherBlockEntity.FRUITS;
    }

    public int fruits(int line) {
        return data.get(CrusherBlockEntity.FRUIT_DATA + line);
    }

    public int stock(int line) {
        return data.get(CrusherBlockEntity.STOCK_DATA + line);
    }

    public int choice() {
        return data.get(CrusherBlockEntity.CHOICE_DATA);
    }

    public boolean working() {
        return data.get(CrusherBlockEntity.WORK_DATA) > 0;
    }
}
