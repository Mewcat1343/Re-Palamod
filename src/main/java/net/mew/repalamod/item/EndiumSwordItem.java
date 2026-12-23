package net.mew.repalamod.item;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;

import net.mew.repalamod.init.RepalamodModItems;

public class EndiumSwordItem extends SwordItem {
	public EndiumSwordItem() {
		super(new Tier() {
			public int getUses() {
				return 5999;
			}

			public float getSpeed() {
				return 17.5f;
			}

			public float getAttackDamageBonus() {
				return 6.1f;
			}

			public int getLevel() {
				return 4;
			}

			public int getEnchantmentValue() {
				return 11;
			}

			public Ingredient getRepairIngredient() {
				return Ingredient.of(new ItemStack(RepalamodModItems.ENDIUM_INGOT.get()));
			}
		}, 3, -2.2f, new Item.Properties().rarity(Rarity.EPIC));
	}
}