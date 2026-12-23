package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class ResistanceWitherUpgradeItem extends Item {
	public ResistanceWitherUpgradeItem() {
		super(new Item.Properties().stacksTo(16).rarity(Rarity.RARE));
	}
}