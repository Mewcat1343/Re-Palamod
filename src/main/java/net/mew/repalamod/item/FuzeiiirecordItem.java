package net.mew.repalamod.item;

import net.minecraftforge.registries.ForgeRegistries;

import net.minecraft.world.item.RecordItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceLocation;

public class FuzeiiirecordItem extends RecordItem {
	public FuzeiiirecordItem() {
		super(3, () -> ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("repalamod:on-m-appelle-fuzeiii")), new Item.Properties().stacksTo(1).rarity(Rarity.RARE), 2700);
	}
}