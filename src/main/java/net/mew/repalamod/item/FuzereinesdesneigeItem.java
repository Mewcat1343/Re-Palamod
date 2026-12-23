package net.mew.repalamod.item;

import net.minecraftforge.registries.ForgeRegistries;

import net.minecraft.world.item.RecordItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceLocation;

public class FuzereinesdesneigeItem extends RecordItem {
	public FuzereinesdesneigeItem() {
		super(5, () -> ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("repalamod:fuze_reine_des_neiges")), new Item.Properties().stacksTo(1).rarity(Rarity.RARE), 4280);
	}
}