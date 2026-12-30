package net.mew.repalamod.item;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;

import net.mew.repalamod.init.RepalamodModItems;
import net.mew.repalamod.modifier.ModifiableHammerItem;

public class TitaneHammerItem extends ModifiableHammerItem {
    public TitaneHammerItem() {
        super(new Tier() {
            public int getUses() {
                return 4999;
            }

            public float getSpeed() {
                return 6f;
            }

            public float getAttackDamageBonus() {
                return 1.7f;
            }

            public int getLevel() {
                return 4;
            }

            public int getEnchantmentValue() {
                return 6;
            }

            public Ingredient getRepairIngredient() {
                return Ingredient.of(new ItemStack(RepalamodModItems.PALADIUM_INGOT.get()));
            }
        }, 1, -3.1f, new Item.Properties());
    }
}