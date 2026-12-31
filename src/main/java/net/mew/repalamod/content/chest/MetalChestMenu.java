package net.mew.repalamod.content.chest;

import net.mew.repalamod.content.backpack.BackpackLayout;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Same arrangement as a backpack without rings. */
public class MetalChestMenu extends AbstractContainerMenu {
    private final Container container;
    private final BackpackLayout layout;

    public static MetalChestMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buffer) {
        BackpackLayout layout = new BackpackLayout(buffer.readVarInt(), 0);
        return new MetalChestMenu(id, inventory, new SimpleContainer(layout.storage), layout);
    }

    MetalChestMenu(int id, Inventory inventory, Container container, BackpackLayout layout) {
        super(MachineRegistry.METAL_CHEST_MENU.get(), id);
        this.container = container;
        this.layout = layout;
        container.startOpen(inventory.player);
        for (int i = 0; i < layout.storage; i++) addSlot(new Slot(container, i, layout.storageSlotX(i), layout.storageSlotY(i)));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column + row * 9 + 9, layout.invSlotX(column), layout.invSlotY(row)));
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, layout.invSlotX(column), layout.hotbarY()));
    }

    public BackpackLayout layout() {
        return layout;
    }

    Container container() {
        return container;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        boolean moved = index < layout.storage ? moveItemStackTo(stack, layout.storage, slots.size(), true) : moveItemStackTo(stack, 0, layout.storage, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        container.stopOpen(player);
    }
}
