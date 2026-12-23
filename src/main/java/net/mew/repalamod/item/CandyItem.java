package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class CandyItem extends Item {
	public CandyItem() {
		super(new Item.Properties().rarity(Rarity.EPIC));
	}
}