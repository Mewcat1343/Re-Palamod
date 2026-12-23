package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class PlayerSaddleItem extends Item {
	public PlayerSaddleItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
	}
}