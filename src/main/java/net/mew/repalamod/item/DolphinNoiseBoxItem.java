package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class DolphinNoiseBoxItem extends Item {
	public DolphinNoiseBoxItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
	}
}