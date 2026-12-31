package net.mew.repalamod.content.golem;

import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import net.mew.repalamod.registry.ModBlocks;

/** The nine stones of a player. */
public class KeeperMenu extends AbstractContainerMenu {
    public static final int WIDTH = 204, HEIGHT = 178, X = 22, STONES_Y = 48;
    private final ContainerLevelAccess access;

    public KeeperMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(GolemKeeper.SLOTS), ContainerLevelAccess.NULL);
    }

    KeeperMenu(int id, Inventory inventory, Container stones, ContainerLevelAccess access) {
        super(MachineRegistry.KEEPER_MENU.get(), id);
        this.access = access;
        for (int i = 0; i < GolemKeeper.SLOTS; i++) {
            addSlot(new Slot(stones, i, X + i * 18, STONES_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(ModItems.GUARDIAN_STONE.get());
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, 9 + row * 9 + column, X + column * 18, 86 + row * 18));
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, X + column * 18, 144));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        if (!(index < GolemKeeper.SLOTS ? moveItemStackTo(stack, GolemKeeper.SLOTS, slots.size(), true) : moveItemStackTo(stack, 0, GolemKeeper.SLOTS, false))) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.GUARDIAN_KEEPER.get());
    }
}
