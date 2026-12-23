package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class VoyanceAmuletItem extends Item {
	public VoyanceAmuletItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
	}
}