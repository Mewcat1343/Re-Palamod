package net.mew.repalamod.content.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import org.jetbrains.annotations.Nullable;
import net.minecraftforge.items.SlotItemHandler;

/** Slots of a machine first, then the player's. Positions given here are where the item is drawn. */
public abstract class MachineMenu extends AbstractContainerMenu {
    protected final ContainerData data;
    protected final IItemHandler items;
    private final BlockPos pos;
    private int machineSlots;

    protected MachineMenu(MenuType<?> type, int id, IItemHandler items, ContainerData data, BlockPos pos) {
        super(type, id);
        this.items = items;
        this.data = data;
        this.pos = pos;
        addDataSlots(data);
    }

    protected void input(int index, int x, int y) {
        input(new SlotItemHandler(items, index, x, y));
    }

    protected void input(Slot slot) {
        addSlot(slot);
        machineSlots++;
    }

    protected void output(int index, int x, int y) {
        addSlot(new SlotItemHandler(items, index, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        machineSlots++;
    }

    protected void inventory(Inventory inventory, int x, int y, int hotbarY) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, 9 + row * 9 + column, x + column * 18, y + row * 18));
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, x + column * 18, hotbarY));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int hotbar = slots.size() - 9;
        boolean moved = index < machineSlots ? moveItemStackTo(stack, machineSlots, slots.size(), true)
                : moveItemStackTo(stack, 0, machineSlots, false)
                || (index < hotbar ? moveItemStackTo(stack, hotbar, slots.size(), false) : moveItemStackTo(stack, machineSlots, hotbar, false));
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return before;
    }

    /** The same machine, not another one put in its place. */
    protected boolean belongsTo(@Nullable BlockEntity entity) {
        return entity instanceof MachineBlockEntity machine && machine.items == items;
    }

    @Override
    public boolean stillValid(Player player) {
        return belongsTo(player.level().getBlockEntity(pos)) && player.distanceToSqr(Vec3.atCenterOf(pos)) <= 64.0D;
    }

    /** Opens the client side of a menu: the items and the numbers then arrive from the server. */
    protected static IItemHandler clientItems(Inventory inventory, BlockPos pos, int slots) {
        return inventory.player.level().getBlockEntity(pos) instanceof MachineBlockEntity machine && machine.items.getSlots() == slots ? machine.items : new ItemStackHandler(slots);
    }
}
