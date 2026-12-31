package net.mew.repalamod.profile;

import java.util.Locale;

/** Multipliers of the advanced mode. 1 keeps the value of the mod, 0 removes the ore or the effect. */
public enum Rate {
    AMETHYST_ORE(Group.WORLD, 5), TITANE_ORE(Group.WORLD, 5), PALADIUM_ORE(Group.WORLD, 5), GREEN_PALADIUM_ORE(Group.WORLD, 5),
    ENDIUM_ORE(Group.WORLD, 5), FINDIUM_ORE(Group.WORLD, 5), TRIXIUM_ORE(Group.WORLD, 5), INVOKER_ORE(Group.WORLD, 5),
    XP_ORE(Group.WORLD, 5), CORRUPTED_ORE(Group.WORLD, 5), UNSTABLE_ORE(Group.WORLD, 5), TREES(Group.WORLD, 5), SHINY_TREES(Group.WORLD, 5), FLOWERS(Group.WORLD, 5), DUNGEONS(Group.WORLD, 5), NATURAL_DUNGEONS(Group.WORLD, 10), LARGE_DUNGEONS(Group.WORLD, 5), CAVERNS(Group.WORLD, 3), MINING_WORLD(Group.WORLD, 5), WORLD_EVENTS(Group.WORLD, 5),
    EXPLOSION_POWER(Group.BALANCE, 3), FURNACE_SPEED(Group.BALANCE, 5), CORRUPTION(Group.BALANCE, 5), BOSS_HEALTH(Group.BALANCE, 5), DUNGEON_DIFFICULTY(Group.BALANCE, 3), DUNGEON_LOOT(Group.BALANCE, 5), JOB_XP(Group.BALANCE, 5), FACTION_POWER(Group.BALANCE, 5), SHOP_SALES(Group.BALANCE, 5);

    public enum Group { WORLD, BALANCE }

    public final Group group;
    public final double max;

    Rate(Group group, double max) {
        this.group = group;
        this.max = max;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public double clamp(double value) {
        return Double.isFinite(value) ? Math.max(0, Math.min(max, value)) : 1;
    }

    public static Rate byId(String id) {
        for (Rate rate : values()) {
            if (rate.id().equals(id)) return rate;
        }
        throw new IllegalArgumentException("Unknown rate: " + id);
    }
}
