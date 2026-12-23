package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class LegendaryStoneOfFortuneItem extends Item {
	public LegendaryStoneOfFortuneItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
	}
}