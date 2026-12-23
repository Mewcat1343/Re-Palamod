package net.mew.repalamod.item;

import net.mew.repalamod.spading_zone.RadiusHoeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.mew.repalamod.init.RepalamodModItems;

public class PaladiumRadiusHoeItem extends RadiusHoeItem {
	public PaladiumRadiusHoeItem() {
		super(new Tier() {
			public int getUses() {
				return 4999;
			}

			public float getSpeed() {
				return 6f;
			}

			public float getAttackDamageBonus() {
				return 2.7f;
			}

			public int getLevel() {
				return 4;
			}

			public int getEnchantmentValue() {
				return 8;
			}

			public Ingredient getRepairIngredient() {
				return Ingredient.of(new ItemStack(RepalamodModItems.PALADIUM_INGOT.get()));
			}
        }, 0, -3f, new Item.Properties().rarity(Rarity.UNCOMMON), 7);
	}
}