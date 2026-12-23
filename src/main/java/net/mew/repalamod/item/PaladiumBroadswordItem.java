package net.mew.repalamod.item;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;

import net.mew.repalamod.init.RepalamodModItems;

public class PaladiumBroadswordItem extends SwordItem {
	public PaladiumBroadswordItem() {
		super(new Tier() {
			public int getUses() {
				return 5599;
			}

			public float getSpeed() {
				return 5.5f;
			}

			public float getAttackDamageBonus() {
				return 7.7f;
			}

			public int getLevel() {
				return 4;
			}

			public int getEnchantmentValue() {
				return 4;
			}

			public Ingredient getRepairIngredient() {
				return Ingredient.of(new ItemStack(RepalamodModItems.PALADIUM_INGOT.get()));
			}
		}, 3, -3.3f, new Item.Properties());
	}
}