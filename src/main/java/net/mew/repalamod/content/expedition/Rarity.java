package net.mew.repalamod.content.expedition;

import net.minecraft.util.RandomSource;

import java.util.Locale;

/** Of a card: a power or a reward. */
public enum Rarity {
    COMMON(0xFF00E35A), RARE(0xFF0A8CF0), EPIC(0xFFA033F5), LEGENDARY(0xFFFF6A7A);

    public final int color;

    Rarity(int color) {
        this.color = color;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** {@code luck} counts from 0 to 10. */
    public static Rarity draw(RandomSource random, int luck) {
        double roll = random.nextDouble();
        if (roll < 0.005D + 0.007D * luck) return LEGENDARY;
        if (roll < 0.05D + 0.025D * luck) return EPIC;
        return roll < 0.30D + 0.04D * luck ? RARE : COMMON;
    }
}
