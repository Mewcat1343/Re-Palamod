package net.mew.repalamod.content.pet;

import net.mew.repalamod.registry.ModItems;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.Supplier;

/** What a pet looks like and gives to its owner. The gifts are choices of this mod. */
public enum PetSpecies {
    SNAIL(() -> MobEffects.LUCK, ModItems.SNAIL_SHELL, 80), AMETHYST_SNAIL(() -> MobEffects.DIG_SPEED, ModItems.AMETHYST_SNAIL_SHELL, 12),
    TITANE_SNAIL(() -> MobEffects.DAMAGE_RESISTANCE, ModItems.TITANE_SNAIL_SHELL, 6), PALADIUM_SNAIL(() -> MobEffects.DAMAGE_BOOST, ModItems.PALADIUM_SNAIL_SHELL, 2),
    CRAB(() -> MobEffects.WATER_BREATHING, null, 0);

    private static final PetSpecies[] VALUES = values();
    public final Supplier<MobEffect> gift;
    /** Left behind by a wild one. */
    @Nullable
    public final Supplier<Item> shell;
    private final int weight;

    PetSpecies(Supplier<MobEffect> gift, @Nullable Supplier<Item> shell, int weight) {
        this.gift = gift;
        this.shell = shell;
        this.weight = weight;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static PetSpecies byIndex(int index) {
        return VALUES[Math.floorMod(index, VALUES.length)];
    }

    static PetSpecies wildSnail(RandomSource random) {
        int roll = random.nextInt(100);
        for (PetSpecies species : VALUES) {
            roll -= species.weight;
            if (roll < 0) return species;
        }
        return SNAIL;
    }
}
