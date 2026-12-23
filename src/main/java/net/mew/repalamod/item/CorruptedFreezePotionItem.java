package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class CorruptedFreezePotionItem extends Item {
	public CorruptedFreezePotionItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
	}
}