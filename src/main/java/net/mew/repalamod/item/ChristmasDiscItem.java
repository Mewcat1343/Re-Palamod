package net.mew.repalamod.item;

import net.minecraftforge.registries.ForgeRegistries;

import net.minecraft.world.item.RecordItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceLocation;

public class ChristmasDiscItem extends RecordItem {
	public ChristmasDiscItem() {
		super(13, () -> ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("repalamod:noel")), new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), 2980);
	}
}