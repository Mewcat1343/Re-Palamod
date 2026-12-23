package net.mew.repalamod.item;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.mew.repalamod.spading_zone.RadiusHoeItem;
import net.mew.repalamod.init.RepalamodModItems;

public class AmethystRadiusHoeItem extends RadiusHoeItem {
    public AmethystRadiusHoeItem() {
		super(new Tier() {
			public int getUses() {
				return 1999;
			}

			public float getSpeed() {
				return 8.5f;
			}

			public float getAttackDamageBonus() {
				return 1.3f;
			}

			public int getLevel() {
				return 3;
			}

			public int getEnchantmentValue() {
				return 9;
			}

			public Ingredient getRepairIngredient() {
				return Ingredient.of(new ItemStack(RepalamodModItems.AMETHYST_INGOT.get()));
			}
        }, 0, -3f, new Item.Properties(), 3);	}
}