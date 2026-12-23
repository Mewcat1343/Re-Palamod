package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class CorruptedLegendaryStoneItem extends Item {
	public CorruptedLegendaryStoneItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
	}
}