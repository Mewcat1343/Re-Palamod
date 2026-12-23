package net.mew.repalamod.item;

import net.minecraftforge.registries.ForgeRegistries;

import net.minecraft.world.item.RecordItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceLocation;

public class MiiChallengeDiscItem extends RecordItem {
	public MiiChallengeDiscItem() {
		super(9, () -> ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("repalamod:miichallgen")), new Item.Properties().stacksTo(1).rarity(Rarity.RARE), 1020);
	}
}