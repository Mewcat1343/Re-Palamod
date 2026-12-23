package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class PredatorWitherGemItem extends Item {
	public PredatorWitherGemItem() {
		super(new Item.Properties().stacksTo(16).rarity(Rarity.RARE));
	}
}