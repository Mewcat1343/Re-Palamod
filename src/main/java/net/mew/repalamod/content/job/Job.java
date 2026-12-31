package net.mew.repalamod.content.job;

import net.mew.repalamod.registry.ModItems;
import net.minecraft.world.item.Item;

import java.util.Locale;
import java.util.function.Supplier;

/** The four jobs. What gives experience, the curve and the bonuses are choices of this mod. */
public enum Job {
    /** One more roll of the drops of an ore, now and then. */
    MINER(ModItems.MINER_XP_BOTTLE, 0xFFEF3926, 1),
    /** The same for ripe crops. */
    FARMER(ModItems.FARMER_XP_BOTTLE, 0xFFFFD101, 2),
    /** More damage to monsters. */
    HUNTER(ModItems.HUNTER_XP_BOTTLE, 0xFF3967FF, 1),
    /** Potions that last longer. */
    ALCHEMIST(ModItems.ALCHEMIST_XP_BOTTLE, 0xFFE04BD0, 3);

    public static final int MAX_LEVEL = 20;
    private static final int[] TOTALS = new int[MAX_LEVEL + 1];
    public final Supplier<Item> icon;
    public final int color, percentPerLevel;

    static {
        // TOTALS[n]: experience to reach level n. The first level needs none.
        for (int level = 2; level <= MAX_LEVEL; level++) TOTALS[level] = TOTALS[level - 1] + (int) Math.round(60 * Math.pow(level - 1, 1.5) / 10) * 10;
    }

    Job(Supplier<Item> icon, int color, int percentPerLevel) {
        this.icon = icon;
        this.color = color;
        this.percentPerLevel = percentPerLevel;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** In percent. A beginner has none. */
    public int bonus(int level) {
        return (level - 1) * percentPerLevel;
    }

    public static int total(int level) {
        return TOTALS[Math.max(1, Math.min(MAX_LEVEL, level))];
    }

    public static int levelOf(int experience) {
        int level = 1;
        while (level < MAX_LEVEL && experience >= TOTALS[level + 1]) level++;
        return level;
    }

    /** Part of the current level already done, from 0 to 1. */
    public static float progress(int experience) {
        int level = levelOf(experience);
        return level == MAX_LEVEL ? 1.0F : (experience - TOTALS[level]) / (float) (TOTALS[level + 1] - TOTALS[level]);
    }
}
