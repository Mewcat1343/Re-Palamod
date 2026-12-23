package net.mew.repalamod.item;

import net.minecraftforge.registries.ForgeRegistries;

import net.minecraft.world.item.RecordItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceLocation;

public class RefuzayDiscItem extends RecordItem {
	public RefuzayDiscItem() {
		super(1, () -> ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("repalamod:refuzay")), new Item.Properties().stacksTo(1).rarity(Rarity.RARE), 3040);
	}
}