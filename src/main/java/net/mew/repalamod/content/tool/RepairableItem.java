package net.mew.repalamod.content.tool;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/** An item with durability that an anvil can repair. */
public class RepairableItem extends Item {
    private final Supplier<Item> repairItem;

    public RepairableItem(Properties properties, Supplier<Item> repairItem) {
        super(properties);
        this.repairItem = repairItem;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairStack) {
        return repairStack.is(repairItem.get());
    }
}
