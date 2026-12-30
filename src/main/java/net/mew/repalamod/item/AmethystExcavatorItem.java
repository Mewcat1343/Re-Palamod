package net.mew.repalamod.item;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;

import net.mew.repalamod.init.RepalamodModItems;
import net.mew.repalamod.modifier.ModifiableExcavatorItem;

public class AmethystExcavatorItem extends ModifiableExcavatorItem {
	public AmethystExcavatorItem() {
		super(new Tier() {
			public int getUses() {
				return 1999;
			}

			public float getSpeed() {
				return 10.5f;
			}

			public float getAttackDamageBonus() {
				return 1f;
			}

			public int getLevel() {
				return 3;
			}

			public int getEnchantmentValue() {
				return 1;
			}

			public Ingredient getRepairIngredient() {
				return Ingredient.of(new ItemStack(RepalamodModItems.AMETHYST_INGOT.get()));
			}
		}, 1, -3f, new Item.Properties());
	}
}