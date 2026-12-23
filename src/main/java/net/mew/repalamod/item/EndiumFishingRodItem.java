package net.mew.repalamod.item;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.FishingRodItem;

import net.mew.repalamod.init.RepalamodModItems;

public class EndiumFishingRodItem extends FishingRodItem {
	public EndiumFishingRodItem() {
		super(new Item.Properties().durability(5).rarity(Rarity.EPIC));
	}

	@Override
	public boolean isValidRepairItem(ItemStack itemstack, ItemStack repairitem) {
		return Ingredient.of(new ItemStack(RepalamodModItems.ENDIUM_NUGGET.get())).test(repairitem);
	}

	@Override
	public int getEnchantmentValue(ItemStack itemstack) {
		return 8;
	}
}