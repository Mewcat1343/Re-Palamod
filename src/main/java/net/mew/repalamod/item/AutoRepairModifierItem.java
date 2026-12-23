package net.mew.repalamod.item;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;

public class AutoRepairModifierItem extends Item {
	public AutoRepairModifierItem() {
		super(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
	}
}