package net.mew.repalamod.item;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;

import net.mew.repalamod.init.RepalamodModItems;

public class GreenPaladiumSeedplanterItem extends Item {
	public GreenPaladiumSeedplanterItem() {
		super(new Item.Properties().durability(4999).rarity(Rarity.UNCOMMON));
	}

	@Override
	public boolean isValidRepairItem(ItemStack itemstack, ItemStack repairitem) {
		return Ingredient.of(new ItemStack(RepalamodModItems.GREEN_PALADIUM_INGOT.get())).test(repairitem);
	}
}