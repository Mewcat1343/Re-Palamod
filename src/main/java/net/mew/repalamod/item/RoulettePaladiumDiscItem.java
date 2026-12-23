package net.mew.repalamod.item;

import net.minecraftforge.registries.ForgeRegistries;

import net.minecraft.world.item.RecordItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceLocation;

public class RoulettePaladiumDiscItem extends RecordItem {
	public RoulettePaladiumDiscItem() {
		super(6, () -> ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("repalamod:roullettepala")), new Item.Properties().stacksTo(1).rarity(Rarity.RARE), 2840);
	}
}