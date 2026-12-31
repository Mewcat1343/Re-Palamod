package net.mew.repalamod.content.alchemy;

import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModFluids;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What each flower gives in the cauldron, and the elixir made of up to three of them. */
public final class Alchemy {
    public static final int FLOWERS = 3;

    public record Essence(MobEffect effect, int seconds) {}

    /** The liquid decides how long the elixir lasts and whether it is thrown. */
    public enum Base {
        WATER(1.0D, false), ANGELIC(2.0D, false), SULFURIC(0.75D, true), SAP(1.5D, false);

        final double length;
        final boolean thrown;

        Base(double length, boolean thrown) {
            this.length = length;
            this.thrown = thrown;
        }

        @Nullable
        public static Base of(Fluid fluid) {
            return fluid.isSame(Fluids.WATER) ? WATER : fluid.isSame(ModFluids.ANGELIC_WATER.get()) ? ANGELIC : fluid.isSame(ModFluids.SULFURIC_WATER.get()) ? SULFURIC : Sap.of(fluid) != null ? SAP : null;
        }
    }

    private static Map<Item, Essence> essences;

    private Alchemy() {}

    private static void add(ItemLike flower, MobEffect effect, int seconds) {
        essences.put(flower.asItem(), new Essence(effect, seconds));
    }

    public static Map<Item, Essence> essences() {
        if (essences != null) return essences;
        essences = new LinkedHashMap<>();
        add(ModBlocks.MINT_FLOWER.get(), MobEffects.MOVEMENT_SPEED, 180);
        add(ModBlocks.CLOVER.get(), MobEffects.JUMP, 180);
        add(ModBlocks.MINERAL_FLOWER.get(), MobEffects.DIG_SPEED, 240);
        add(ModBlocks.HUNTER_FLOWER.get(), MobEffects.NIGHT_VISION, 300);
        add(ModBlocks.ORTIE.get(), MobEffects.WATER_BREATHING, 300);
        add(ModBlocks.ABSINTHE.get(), MobEffects.DOLPHINS_GRACE, 180);
        add(ModBlocks.SAUGE.get(), MobEffects.DAMAGE_BOOST, 120);
        add(ModBlocks.PALADIUM_FLOWER.get(), MobEffects.DAMAGE_RESISTANCE, 90);
        add(ModBlocks.HARPAGOPHYTUM.get(), MobEffects.REGENERATION, 30);
        add(ModBlocks.ACTAEAPACHYPODA.get(), MobEffects.HEALTH_BOOST, 180);
        add(ModBlocks.LUCKY_FLOWER.get(), MobEffects.LUCK, 300);
        add(ModBlocks.ENDIUM_FLOWER.get(), MobEffects.INVISIBILITY, 180);
        add(ModBlocks.CLATHRUSARCHERI.get(), MobEffects.MOVEMENT_SLOWDOWN, 60);
        add(Items.WITHER_ROSE, MobEffects.WITHER, 20);
        return essences;
    }

    /** The same flower twice makes the effect stronger and shorter; a third one only makes it last. */
    public static ItemStack brew(List<ItemStack> flowers, Base base) {
        Map<Item, Integer> counts = new LinkedHashMap<>();
        for (ItemStack flower : flowers) if (essences().containsKey(flower.getItem())) counts.merge(flower.getItem(), 1, Integer::sum);
        if (counts.isEmpty()) return ItemStack.EMPTY;
        List<MobEffectInstance> effects = new ArrayList<>();
        counts.forEach((flower, count) -> {
            Essence essence = essences().get(flower);
            double length = base.length * (count == 1 ? 1.0D : count == 2 ? 0.6D : 1.2D);
            effects.add(new MobEffectInstance(essence.effect, (int) (essence.seconds * 20 * length), count == 1 ? 0 : 1));
        });
        ItemStack elixir = new ItemStack(base.thrown ? Items.SPLASH_POTION : Items.POTION);
        PotionUtils.setCustomEffects(elixir, effects);
        elixir.getOrCreateTag().putInt("CustomPotionColor", PotionUtils.getColor(effects));
        elixir.setHoverName(Component.translatable("item.repalamod.elixir").withStyle(style -> style.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE)));
        return elixir;
    }
}
