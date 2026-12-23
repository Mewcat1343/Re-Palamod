package net.mew.repalamod.item;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;

import net.mew.repalamod.init.RepalamodModItems;

public class TitaneFastswordItem extends SwordItem {
	public TitaneFastswordItem() {
		super(new Tier() {
			public int getUses() {
				return 37;
			}

			public float getSpeed() {
				return 9f;
			}

			public float getAttackDamageBonus() {
				return -0.3f;
			}

			public int getLevel() {
				return 3;
			}

			public int getEnchantmentValue() {
				return 2;
			}

			public Ingredient getRepairIngredient() {
				return Ingredient.of(new ItemStack(RepalamodModItems.TITANE_INGOT.get()));
			}
		}, 3, -2.1f, new Item.Properties());
	}
}