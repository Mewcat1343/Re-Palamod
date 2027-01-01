package net.mew.repalamod.content.faction;

import java.util.Locale;

/** The buildings of the village of a faction. Its bank pays for them, and each level asks for as many levels of the faction. */
public enum Village {
    /** Two members more for each level. */
    HOUSES(2),
    /** Power, and so chunks. */
    WATCHTOWER(5),
    /** Percents less damage on the land of the faction. */
    RAMPARTS(3),
    /** Percents more from the quests of the faction. */
    MARKET(20),
    /** Half seconds less before the journey to the base. */
    PORTAL(1);

    public static final int TOP = 5;
    private static final long FIRST = 2000;
    /** What each level brings. */
    public final int gain;

    Village(int gain) {
        this.gain = gain;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** For the next level: 2 000, 4 000, 8 000, 16 000, 32 000. */
    public static long cost(int level) {
        return FIRST << level;
    }

    /** The level that the faction needs for the next one of a building. */
    public static int needed(int level) {
        return 1 + level * 2;
    }
}
