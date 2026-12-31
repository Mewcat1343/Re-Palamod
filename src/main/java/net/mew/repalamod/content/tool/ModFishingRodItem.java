package net.mew.repalamod.content.tool;

import net.mew.repalamod.material.RecentStats;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

public class ModFishingRodItem extends FishingRodItem {
    private final int enchantmentValue;
    private final Supplier<Item> repairItem;

    public ModFishingRodItem(Properties properties, int enchantmentValue, Supplier<Item> repairItem) {
        super(properties);
        this.enchantmentValue = enchantmentValue;
        this.repairItem = repairItem;
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return RecentStats.durability(this, super.getMaxDamage(stack));
    }

    @Override
    public int getEnchantmentValue(ItemStack stack) {
        return enchantmentValue;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairStack) {
        return repairStack.is(repairItem.get());
    }
}
