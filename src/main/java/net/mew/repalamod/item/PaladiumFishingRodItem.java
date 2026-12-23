package net.mew.repalamod.item;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.FishingRodItem;

import net.mew.repalamod.init.RepalamodModItems;

public class PaladiumFishingRodItem extends FishingRodItem {
	public PaladiumFishingRodItem() {
		super(new Item.Properties().durability(32).rarity(Rarity.UNCOMMON));
	}

	@Override
	public boolean isValidRepairItem(ItemStack itemstack, ItemStack repairitem) {
		return Ingredient.of(new ItemStack(RepalamodModItems.PALADIUM_INGOT.get())).test(repairitem);
	}

	@Override
	public int getEnchantmentValue(ItemStack itemstack) {
		return 7;
	}
}