package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class SupremeWitherGemItem extends Item {
	public SupremeWitherGemItem() {
		super(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC));
	}
}