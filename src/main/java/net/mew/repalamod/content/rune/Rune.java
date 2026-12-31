package net.mew.repalamod.content.rune;

import net.mew.repalamod.registry.ModTags;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A rune: its tier, from 1 to 4, and one or two statistics. The same tag is on the rune itself and on the piece of
 * equipment it has been merged with.
 */
public record Rune(int tier, Map<RuneStat, Integer> stats) {
    public static final int TIERS = 4;
    /** Points drawn for each statistic, from the first tier to the last. */
    private static final int[] LEAST = {1, 2, 4, 6}, MOST = {2, 4, 6, 9};
    private static final float SINGLE = 0.5F;
    private static final String ROOT = "repalamod_rune";

    /** Two statistics; a common rune may have only one. */
    public static Rune draw(int tier, RandomSource random) {
        List<RuneStat> all = new ArrayList<>(List.of(RuneStat.values()));
        Collections.shuffle(all, new java.util.Random(random.nextLong()));
        Map<RuneStat, Integer> stats = new EnumMap<>(RuneStat.class);
        int count = tier == 1 && random.nextFloat() < SINGLE ? 1 : 2;
        for (RuneStat stat : all.subList(0, count)) stats.put(stat, Mth.nextInt(random, LEAST[tier - 1], MOST[tier - 1]));
        return new Rune(tier, stats);
    }

    /** One tier more, for the price of another rune of the same tier: the statistics they share are added. Null when they do not go together. */
    @Nullable
    public Rune merge(Rune other) {
        if (tier != other.tier || tier >= TIERS) return null;
        Map<RuneStat, Integer> sum = new EnumMap<>(RuneStat.class);
        stats.forEach((stat, points) -> sum.put(stat, Math.max(LEAST[tier], points + other.stats.getOrDefault(stat, 0))));
        return new Rune(tier + 1, sum);
    }

    /** Null on a rune whose statistics are not drawn yet, and on equipment without a rune. */
    @Nullable
    public static Rune of(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(ROOT);
        if (tag == null) return null;
        Map<RuneStat, Integer> stats = new EnumMap<>(RuneStat.class);
        for (String key : tag.getAllKeys()) {
            RuneStat stat = RuneStat.byId(key);
            if (stat != null) stats.put(stat, tag.getInt(key));
        }
        return stats.isEmpty() ? null : new Rune(Mth.clamp(tag.getInt("Tier"), 1, TIERS), stats);
    }

    public void write(ItemStack stack) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Tier", tier);
        stats.forEach((stat, points) -> tag.putInt(stat.id(), points));
        stack.getOrCreateTag().put(ROOT, tag);
    }

    /** Only the equipment of the dungeons, and one rune each, for good. */
    public static boolean canTake(ItemStack gear) {
        return gear.is(ModTags.DUNGEON_GEAR) && of(gear) == null;
    }
}
