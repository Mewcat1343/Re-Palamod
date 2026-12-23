package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class X10XPPotionItem extends Item {
	public X10XPPotionItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
	}
}