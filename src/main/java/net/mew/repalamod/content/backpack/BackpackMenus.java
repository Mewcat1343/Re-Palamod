package net.mew.repalamod.content.backpack;

import net.mew.repalamod.content.ring.RingItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class BackpackMenus extends AbstractContainerMenu {
    private final ItemStack backpack;
    private final int backpackSlot;
    private final BackpackLayout layout;
    private final int color;

    public static BackpackMenus fromNetwork(int id, Inventory inv, FriendlyByteBuf buf) {
        int storage = buf.readVarInt();
        int ringLines = buf.readVarInt();
        int color = buf.readInt();
        int slot = buf.readVarInt();
        BackpackLayout layout = new BackpackLayout(storage, ringLines);
        return new BackpackMenus(id, inv, new SimpleContainer(layout.storage + layout.ringCount),
                ItemStack.EMPTY, slot, layout, color);
    }

    public BackpackMenus(int id, Inventory inv, Container container, ItemStack backpack,
                         int backpackSlot, BackpackLayout layout, int color) {
        super(BackpackMenuTypes.BACKPACK.get(), id);
        this.backpack = backpack;
        this.backpackSlot = backpackSlot;
        this.layout = layout;
        this.color = color;

        for (int i = 0; i < layout.storage; i++) {
            addSlot(new Slot(container, i, layout.storageSlotX(i), layout.storageSlotY(i)) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !(stack.getItem() instanceof BackpackItem);
                }
            });
        }
        for (int i = 0; i < layout.ringCount; i++) {
            addSlot(new Slot(container, layout.storage + i, layout.ringSlotX(i), layout.ringSlotY(i)) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof RingItem;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(lockable(inv, c + r * 9 + 9, layout.invSlotX(c), layout.invSlotY(r), backpackSlot));
            }
        }
        for (int c = 0; c < 9; c++) {
            addSlot(lockable(inv, c, layout.invSlotX(c), layout.hotbarY(), backpackSlot));
        }
    }

    private static Slot lockable(Inventory inv, int index, int x, int y, int locked) {
        return new Slot(inv, index, x, y) {
            @Override
            public boolean mayPickup(Player player) {
                return index != locked;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return index != locked;
            }
        };
    }

    public BackpackLayout layout() { return layout; }
    public int color() { return color; }

    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        if (slotId >= 0 && slotId < slots.size()) {
            Slot slot = slots.get(slotId);
            if (slot.container == player.getInventory() && slot.getContainerSlot() == backpackSlot) return;
        }
        if (type == ClickType.SWAP && button == backpackSlot) return;
        super.clicked(slotId, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int storageEnd = layout.storage;
        int ringEnd = storageEnd + layout.ringCount;

        if (index < ringEnd) {
            if (!moveItemStackTo(stack, ringEnd, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof RingItem && layout.ringCount > 0) {
            if (!moveItemStackTo(stack, storageEnd, ringEnd, false)
                    && !moveItemStackTo(stack, 0, storageEnd, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, storageEnd, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        if (player.level().isClientSide) return true;
        return !backpack.isEmpty() && player.getInventory().getItem(backpackSlot) == backpack;
    }
}
