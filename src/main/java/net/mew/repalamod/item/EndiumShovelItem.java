package net.mew.repalamod.item;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;

import net.mew.repalamod.init.RepalamodModItems;

public class EndiumShovelItem extends ShovelItem {
	public EndiumShovelItem() {
		super(new Tier() {
			public int getUses() {
				return 5999;
			}

			public float getSpeed() {
				return 12.5f;
			}

			public float getAttackDamageBonus() {
				return 3.9f;
			}

			public int getLevel() {
				return 4;
			}

			public int getEnchantmentValue() {
				return 15;
			}

			public Ingredient getRepairIngredient() {
				return Ingredient.of(new ItemStack(RepalamodModItems.ENDIUM_INGOT.get()));
			}
		}, 1, -2.9f, new Item.Properties().rarity(Rarity.EPIC));
	}
}