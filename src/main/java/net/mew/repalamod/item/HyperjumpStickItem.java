package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class HyperjumpStickItem extends Item {
	public HyperjumpStickItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
	}
}