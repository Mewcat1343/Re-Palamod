package net.mew.repalamod.item;

import net.minecraftforge.registries.ForgeRegistries;

import net.minecraft.world.item.RecordItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceLocation;

public class PaladiumBestSongDiscItem extends RecordItem {
	public PaladiumBestSongDiscItem() {
		super(15, () -> ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("repalamod:paladium_best_song")), new Item.Properties().stacksTo(1).rarity(Rarity.RARE), 700);
	}
}