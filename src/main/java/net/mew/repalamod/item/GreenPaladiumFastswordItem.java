package net.mew.repalamod.item;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;

import net.mew.repalamod.init.RepalamodModItems;

public class GreenPaladiumFastswordItem extends SwordItem {
	public GreenPaladiumFastswordItem() {
		super(new Tier() {
			public int getUses() {
				return 68;
			}

			public float getSpeed() {
				return 6.5f;
			}

			public float getAttackDamageBonus() {
				return 0.9f;
			}

			public int getLevel() {
				return 4;
			}

			public int getEnchantmentValue() {
				return 11;
			}

			public Ingredient getRepairIngredient() {
				return Ingredient.of(new ItemStack(RepalamodModItems.GREEN_PALADIUM_INGOT.get()));
			}
		}, 3, -1.8f, new Item.Properties().rarity(Rarity.UNCOMMON));
	}
}