package net.mew.repalamod.content.backpack;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

public final class BackpackContainer extends SimpleContainer {
    public static final int MAX_SLOTS = 128;
    private final ItemStack backpack;
    private boolean loading = true;

    public BackpackContainer(ServerPlayer player, ItemStack backpack, int size) {
        super(size);
        if (size > MAX_SLOTS) {
            throw new IllegalArgumentException(
                    "Backpack too large: " + size + " slots (max " + MAX_SLOTS + ")");
        }
        this.backpack = backpack;
        NonNullList<ItemStack> stored = read(backpack);
        for (int i = 0; i < MAX_SLOTS; i++) {
            ItemStack stack = stored.get(i);
            if (stack.isEmpty()) continue;
            if (i < size) setItem(i, stack);
            else ItemHandlerHelper.giveItemToPlayer(player, stack);
        }
        loading = false;
        save();
    }

    public static NonNullList<ItemStack> read(ItemStack backpack) {
        NonNullList<ItemStack> items = NonNullList.withSize(MAX_SLOTS, ItemStack.EMPTY);
        if (backpack.hasTag()) ContainerHelper.loadAllItems(backpack.getTag(), items);
        return items;
    }

    public static void write(ItemStack backpack, NonNullList<ItemStack> items) {
        CompoundTag tag = backpack.getOrCreateTag();
        tag.remove("Items");
        ContainerHelper.saveAllItems(tag, items, false);
    }

    private void save() {
        NonNullList<ItemStack> items = NonNullList.withSize(MAX_SLOTS, ItemStack.EMPTY);
        for (int i = 0; i < getContainerSize(); i++) items.set(i, getItem(i));
        write(backpack, items);
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (!loading) save();
    }
}
