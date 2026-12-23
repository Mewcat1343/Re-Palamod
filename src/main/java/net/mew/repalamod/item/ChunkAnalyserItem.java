package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class ChunkAnalyserItem extends Item {
	public ChunkAnalyserItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
	}
}