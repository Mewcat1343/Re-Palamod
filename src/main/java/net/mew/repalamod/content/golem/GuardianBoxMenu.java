package net.mew.repalamod.content.golem;

import net.mew.repalamod.content.machine.MachineMenu;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

import javax.annotation.Nullable;

/** The places follow the cases painted on the window of Paladium. */
public class GuardianBoxMenu extends MachineMenu {
    public static final int WIDTH = 422, HEIGHT = 236, GOLEM_Y = 88;
    public static final int[] GOLEM_X = {100, 161, 219};
    /** Buttons 0 to 3 choose the metal, the next three give a golem back. */
    public static final int BACK = 4;
    @Nullable
    private final GuardianBoxEntity box;

    public static GuardianBoxMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        return new GuardianBoxMenu(id, inventory, clientItems(inventory, pos, GuardianBoxEntity.SLOTS), new SimpleContainerData(GuardianBoxEntity.DATA), pos, null);
    }

    GuardianBoxMenu(int id, Inventory inventory, GuardianBoxEntity box) {
        this(id, inventory, box.items, box.data(), box.getBlockPos(), box);
    }

    private GuardianBoxMenu(int id, Inventory inventory, IItemHandler items, ContainerData data, BlockPos pos, @Nullable GuardianBoxEntity box) {
        super(MachineRegistry.GUARDIAN_BOX_MENU.get(), id, items, data, pos);
        this.box = box;
        for (int i = 0; i < GuardianBoxEntity.GOLEMS; i++) input(i, GOLEM_X[i], GOLEM_Y);
        for (int i = 0; i < 3; i++) input(GuardianBoxEntity.FOOD + i, 77 + i * 20, 138);
        for (int i = 0; i < 5; i++) output(GuardianBoxEntity.OUTPUT + i, 77 + i * 20, 171);
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, 9 + row * 9 + column, 185 + Math.round(column * 17.75F), 134 + Math.round(row * 17.8F)));
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 185 + Math.round(column * 17.75F), 192));
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (box == null || button < 0) return false;
        if (button < BACK) {
            box.choose(button);
            return true;
        }
        if (button >= BACK + GuardianBoxEntity.GOLEMS) return false;
        ItemStack golem = box.items.extractItem(button - BACK, 1, false);
        if (!golem.isEmpty()) player.getInventory().placeItemBackInInventory(golem);
        return true;
    }

    public int choice() {
        return data.get(GuardianBoxEntity.CHOICE_DATA);
    }

    public int best() {
        return data.get(GuardianBoxEntity.BEST_DATA);
    }

    public int delay() {
        return data.get(GuardianBoxEntity.DELAY_DATA);
    }
}
