package net.mew.repalamod.content.mount;

import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The bags of a mount, as many as its level allows, and the place of the horn of a Dancarok. */
public class MountMenu extends AbstractContainerMenu {
    public static final int WIDTH = 236, HEIGHT = 242, BAGS_X = 58, BAGS_Y = 47, HORN_X = 24, HORN_Y = 47;
    public final int bags;
    public final boolean horn;
    private final int own;

    public static MountMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buffer) {
        return new MountMenu(id, inventory, new SimpleContainer(Mounts.SLOTS + 1), buffer.readVarInt(), buffer.readBoolean());
    }

    MountMenu(int id, Inventory inventory, Container items, int bags, boolean horn) {
        super(MachineRegistry.MOUNT_MENU.get(), id);
        this.bags = bags;
        this.horn = horn;
        for (int i = 0; i < bags; i++) addSlot(new Slot(items, i, BAGS_X + i % 9 * 18, BAGS_Y + i / 9 * 18));
        if (horn) {
            addSlot(new Slot(items, Mounts.HORN, HORN_X, HORN_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof HornItem;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        own = slots.size();
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, 9 + row * 9 + column, BAGS_X + column * 18, 148 + row * 18));
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, BAGS_X + column * 18, 206));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        boolean moved = index < own ? moveItemStackTo(stack, own, slots.size(), true)
                : horn && stack.getItem() instanceof HornItem && moveItemStackTo(stack, bags, own, false) || bags > 0 && moveItemStackTo(stack, 0, bags, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
