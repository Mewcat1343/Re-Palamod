package net.mew.repalamod.material;

import net.mew.repalamod.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/** Mining level and repair item shared by the tools of a material. The other values differ from one tool to the next. */
public enum ToolMaterial {
    AMETHYST(3, () -> ModItems.AMETHYST_INGOT),
    TITANE(3, () -> ModItems.TITANE_INGOT),
    PALADIUM(4, () -> ModItems.PALADIUM_INGOT),
    GREEN_PALADIUM(4, () -> ModItems.GREEN_PALADIUM_INGOT),
    ENDIUM(4, () -> ModItems.ENDIUM_INGOT),
    FINDIUM(3, () -> ModItems.FINDIUM),
    CORRUPTED_STEEL(4, () -> ModItems.CORRUPTED_STEEL_PLATE);

    private final int level;
    private final Supplier<RegistryObject<Item>> repairItem;

    ToolMaterial(int level, Supplier<RegistryObject<Item>> repairItem) {
        this.level = level;
        this.repairItem = repairItem;
    }

    public Tier tier(int uses, float speed, float attackDamageBonus, int enchantmentValue) {
        return new Stats(uses, speed, attackDamageBonus, level, enchantmentValue, repairItem);
    }

    private record Stats(int uses, float speed, float attackDamageBonus, int level, int enchantmentValue,
                         Supplier<RegistryObject<Item>> repairItem) implements Tier {
        @Override
        public int getUses() {
            return uses;
        }

        @Override
        public float getSpeed() {
            return speed;
        }

        @Override
        public float getAttackDamageBonus() {
            return attackDamageBonus;
        }

        @Override
        public int getLevel() {
            return level;
        }

        @Override
        public int getEnchantmentValue() {
            return enchantmentValue;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(repairItem.get().get());
        }
    }
}
