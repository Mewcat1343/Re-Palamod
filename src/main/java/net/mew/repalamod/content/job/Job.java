package net.mew.repalamod.content.job;

import net.mew.repalamod.profile.Choice;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * The four jobs. Their {@link JobTable table} has the twenty steps of the Bedrock server. A world with a hundred levels
 * has one step every five levels. The curve and the bonuses are choices of this mod.
 */
public enum Job {
    /** One more roll of the drops of an ore, now and then. */
    MINER(ModItems.MINER_XP_BOTTLE, 0xFFEF3926, 1),
    /** The same for ripe crops. */
    FARMER(ModItems.FARMER_XP_BOTTLE, 0xFFFFD101, 2),
    /** More damage to monsters. */
    HUNTER(ModItems.HUNTER_XP_BOTTLE, 0xFF3967FF, 1),
    /** Potions that last longer. */
    ALCHEMIST(ModItems.ALCHEMIST_XP_BOTTLE, 0xFFE04BD0, 3);

    public static final int STEPS = 20;
    private static final int HUNDRED = 100, ENDLESS = 9999;
    /** The pace of the curve: four times slower than before the version 0.21.2. */
    static final double BASE = 154, FORMER_BASE = 38.5D;
    /** Totals of experience by level, the first one needs none. */
    private static final int[] SHORT = curve(STEPS), LONG = curve(HUNDRED);
    public final Supplier<Item> icon;
    public final int color, percentPerStep;

    Job(Supplier<Item> icon, int color, int percentPerStep) {
        this.icon = icon;
        this.color = color;
        this.percentPerStep = percentPerStep;
    }

    /** A hundred levels ask twice as much as twenty. */
    private static int[] curve(int levels) {
        int[] totals = new int[levels + 1];
        for (int level = 2; level <= levels; level++) {
            double step = 1 + (level - 1) * (STEPS - 1.0D) / (levels - 1);
            totals[level] = (int) Math.round(BASE * (levels == STEPS ? 1 : 2) * (Math.pow(step - 0.5D, 2.6D) - Math.pow(0.5D, 2.6D)) / 10) * 10;
        }
        return totals;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    private static boolean isShort() {
        return Profiles.current().get(Choice.JOB_LEVELS) == 0;
    }

    public static boolean isEndless() {
        return Profiles.current().get(Choice.JOB_LEVELS) == 2;
    }

    public static int maxLevel() {
        return isShort() ? STEPS : isEndless() ? ENDLESS : HUNDRED;
    }

    /** The step of the table a level has reached. */
    public static int step(int level) {
        return isShort() ? Math.min(STEPS, level) : Mth.clamp(level / (HUNDRED / STEPS), 1, STEPS);
    }

    /** The first level of a step. */
    public static int levelOfStep(int step) {
        return isShort() || step <= 1 ? step : step * (HUNDRED / STEPS);
    }

    /** In percent. A beginner has none. */
    public int bonus(int level) {
        return (step(level) - 1) * percentPerStep;
    }

    /** Experience to reach a level. Past a hundred, each one asks as much as the last one. */
    public static int total(int level) {
        int[] totals = isShort() ? SHORT : LONG;
        level = Mth.clamp(level, 1, maxLevel());
        int last = totals.length - 1;
        return level <= last ? totals[level] : totals[last] + (level - last) * (totals[last] - totals[last - 1]);
    }

    public static int levelOf(int experience) {
        int[] totals = isShort() ? SHORT : LONG;
        int last = totals.length - 1;
        if (experience >= totals[last]) return Math.min(maxLevel(), last + (experience - totals[last]) / (totals[last] - totals[last - 1]));
        int level = 1;
        while (experience >= totals[level + 1]) level++;
        return level;
    }

    /** Part of the current level already done, from 0 to 1. */
    public static float progress(int experience) {
        int level = levelOf(experience);
        return level == maxLevel() ? 1.0F : (experience - total(level)) / (float) (total(level + 1) - total(level));
    }
}
