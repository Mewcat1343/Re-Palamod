package net.mew.repalamod.item;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;

import net.mew.repalamod.init.RepalamodModItems;

public class GreenPaladiumBroadswordItem extends SwordItem {
	public GreenPaladiumBroadswordItem() {
		super(new Tier() {
			public int getUses() {
				return 5599;
			}

			public float getSpeed() {
				return 3.5f;
			}

			public float getAttackDamageBonus() {
				return 7.6f;
			}

			public int getLevel() {
				return 4;
			}

			public int getEnchantmentValue() {
				return 5;
			}

			public Ingredient getRepairIngredient() {
				return Ingredient.of(new ItemStack(RepalamodModItems.GREEN_PALADIUM_INGOT.get()));
			}
		}, 3, -3.2f, new Item.Properties().rarity(Rarity.UNCOMMON));
	}
}