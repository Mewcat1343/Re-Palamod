package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class MagicalToolItem extends Item {
	public MagicalToolItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
	}
}