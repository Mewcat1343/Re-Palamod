package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class TeleportationStickItem extends Item {
	public TeleportationStickItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
	}
}