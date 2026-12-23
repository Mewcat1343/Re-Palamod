package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class AdminRadioItem extends Item {
	public AdminRadioItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
	}
}