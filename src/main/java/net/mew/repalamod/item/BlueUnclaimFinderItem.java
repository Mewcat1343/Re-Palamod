package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class BlueUnclaimFinderItem extends Item {
	public BlueUnclaimFinderItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
	}
}