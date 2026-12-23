package net.mew.repalamod.item;

import net.mew.repalamod.spading_zone.RadiusHoeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.mew.repalamod.init.RepalamodModItems;

public class TitaneRadiusHoeItem extends RadiusHoeItem {
	public TitaneRadiusHoeItem() {
		super(new Tier() {
			public int getUses() {
				return 2999;
			}

			public float getSpeed() {
				return 9.5f;
			}

			public float getAttackDamageBonus() {
				return 1.5f;
			}

			public int getLevel() {
				return 3;
			}

			public int getEnchantmentValue() {
				return 3;
			}

			public Ingredient getRepairIngredient() {
				return Ingredient.of(new ItemStack(RepalamodModItems.TITANE_INGOT.get()));
			}
        }, 0, -3f, new Item.Properties().rarity(Rarity.COMMON), 5);
	}
}