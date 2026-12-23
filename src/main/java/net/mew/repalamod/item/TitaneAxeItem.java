package net.mew.repalamod.item;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.AxeItem;

import net.mew.repalamod.init.RepalamodModItems;

public class TitaneAxeItem extends AxeItem {
	public TitaneAxeItem() {
		super(new Tier() {
			public int getUses() {
				return 2999;
			}

			public float getSpeed() {
				return 10f;
			}

			public float getAttackDamageBonus() {
				return 6.8f;
			}

			public int getLevel() {
				return 3;
			}

			public int getEnchantmentValue() {
				return 4;
			}

			public Ingredient getRepairIngredient() {
				return Ingredient.of(new ItemStack(RepalamodModItems.TITANE_INGOT.get()));
			}
		}, 1, -3.1f, new Item.Properties());
	}
}