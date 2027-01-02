package net.mew.repalamod.content.clicker;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.function.Supplier;

/** Namuu's shelves: eight goods for a week and four for a day, drawn for each player, then a bottle of experience for each job every week. They cost minutes of what the buildings make. */
public final class ClickerShop {
    public static final int WEEKLY = 8, DAILY = 4, JOBS = WEEKLY + DAILY, ALL = JOBS + 4;

    /** {@code most}: how many times it may be bought before the shelf changes. */
    record Good(Supplier<? extends ItemLike> item, int count, int minutes, int most) {}

    /** What a player sees. {@code left}: how many may still be bought. */
    public record Offer(ItemStack stack, double price, int left) {}

    private static final List<Good> WEEK = List.of(
            new Good(ModItems.PALADIUM_INGOT, 2, 40, 3), new Good(ModBlocks.PALADIUM_LUCKY_BLOCK, 1, 60, 2), new Good(ModItems.TITANE_INGOT, 6, 30, 3), new Good(ModItems.AMETHYST_INGOT, 12, 25, 3),
            new Good(ModItems.GIFT, 1, 90, 1), new Good(() -> Items.EXPERIENCE_BOTTLE, 16, 30, 2), new Good(() -> Items.DIAMOND, 4, 35, 3), new Good(() -> Items.GOLDEN_APPLE, 2, 30, 3), new Good(ModItems.ENDIUM_NUGGET, 1, 120, 1),
            new Good(ModBlocks.CAVEBLOCK, 2, 45, 2), new Good(() -> Items.ENDER_PEARL, 8, 25, 3), new Good(ModItems.MINI_GOLEM, 1, 110, 1), new Good(ModItems.PALADIUM_PICKAXE, 1, 75, 1), new Good(() -> Items.NAME_TAG, 2, 20, 2));
    private static final List<Good> DAY = List.of(
            new Good(ModItems.GREEN_GLUEBALL, 8, 10, 3), new Good(ModItems.XP_BERRY, 6, 12, 3), new Good(() -> Items.IRON_INGOT, 16, 10, 4), new Good(() -> Items.GOLD_INGOT, 8, 12, 4), new Good(ModItems.PALADIUM_NUGGET, 4, 15, 3),
            new Good(() -> Items.COOKED_BEEF, 16, 6, 4), new Good(() -> Items.EXPERIENCE_BOTTLE, 8, 12, 3), new Good(() -> Items.OBSIDIAN, 8, 10, 3), new Good(ModItems.AMETHYST_NUGGET, 9, 8, 4), new Good(() -> Items.BONE_MEAL, 32, 6, 4));
    private static final List<Good> BOTTLES = List.of(new Good(ModItems.MINER_XP_BOTTLE, 1, 50, 2), new Good(ModItems.FARMER_XP_BOTTLE, 1, 50, 2), new Good(ModItems.HUNTER_XP_BOTTLE, 1, 50, 2), new Good(ModItems.ALCHEMIST_XP_BOTTLE, 1, 50, 2));
    /** The least that a minute is counted for: an empty factory buys nothing for free. */
    private static final double LEAST_PER_SECOND = 20;

    private ClickerShop() {}

    private static List<Good> draw(List<Good> goods, int count, UUID player, long turn) {
        List<Good> all = new ArrayList<>(goods);
        Collections.shuffle(all, new Random(player.getMostSignificantBits() * 31 + turn * 0x9E3779B97F4A7C15L + count));
        return all.subList(0, count);
    }

    static Good good(UUID player, int place, long day) {
        if (place >= JOBS) return BOTTLES.get(place - JOBS);
        return place < WEEKLY ? draw(WEEK, WEEKLY, player, week(day)).get(place) : draw(DAY, DAILY, player, day).get(place - WEEKLY);
    }

    /** The last shelf goes with the jobs. */
    static int size() {
        return Profiles.server().is(Toggle.JOBS) ? ALL : JOBS;
    }

    static long week(long day) {
        return Math.floorDiv(day - 4, 7);
    }

    /** A third more each time, as in the original. */
    static double price(Good good, double perSecond, int bought) {
        return Math.ceil(good.minutes * 60 * Math.max(LEAST_PER_SECOND, perSecond) * (1 + bought / 3.0));
    }

    static List<Offer> offers(UUID player, long day, double perSecond, int[] bought) {
        List<Offer> offers = new ArrayList<>();
        for (int i = 0; i < size(); i++) {
            Good good = good(player, i, day);
            offers.add(new Offer(stack(good), price(good, perSecond, bought[i]), good.most - bought[i]));
        }
        return offers;
    }

    static ItemStack stack(Good good) {
        return new ItemStack(good.item.get(), good.count);
    }
}
