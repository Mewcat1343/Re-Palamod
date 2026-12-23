package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class CorruptedChronometerItem extends Item {
	public CorruptedChronometerItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
	}
}