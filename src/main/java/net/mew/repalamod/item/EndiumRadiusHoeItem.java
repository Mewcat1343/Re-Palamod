package net.mew.repalamod.item;

import net.mew.repalamod.spading_zone.RadiusHoeItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.HoeItem;

import net.mew.repalamod.init.RepalamodModItems;

public class EndiumRadiusHoeItem extends RadiusHoeItem {
	public EndiumRadiusHoeItem() {
		super(new Tier() {
			public int getUses() {
				return 5999;
			}

			public float getSpeed() {
				return 8f;
			}

			public float getAttackDamageBonus() {
				return 3.6f;
			}

			public int getLevel() {
				return 4;
			}

			public int getEnchantmentValue() {
				return 14;
			}

			public Ingredient getRepairIngredient() {
				return Ingredient.of(new ItemStack(RepalamodModItems.ENDIUM_INGOT.get()));
			}
        }, 0, -3f, new Item.Properties().rarity(Rarity.EPIC), 11);
	}
}