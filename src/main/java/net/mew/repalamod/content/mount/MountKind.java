package net.mew.repalamod.content.mount;

import net.minecraft.network.chat.Component;

import java.util.Locale;

/** The three mounts of Paladium: one flies, one runs, one digs. Health and slots are those of its wiki. */
public enum MountKind {
    RAVIROK(1, 9, 0.13F, 0.13F, 0.0F, 30, 0xFFE8E8E8),
    TEDAROK(2, 18, 0.16F, 0.208F, 1.0F, 50, 0xFF5CFF3B),
    DANCAROK(4, 36, 0.11F, 0.208F, 0.76F, 80, 0xFFEF9A1F);

    /** Water run of the Tedarok. */
    static final int WATER_RUN_LEVEL = 50;

    public final int healthPerLevel, slots, wildHealth, color;
    final float walk, run, jump;

    MountKind(int healthPerLevel, int slots, float walk, float run, float jump, int wildHealth, int color) {
        this.healthPerLevel = healthPerLevel;
        this.slots = slots;
        this.walk = walk;
        this.run = run;
        this.jump = jump;
        this.wildHealth = wildHealth;
        this.color = color;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable("entity.repalamod." + id());
    }

    public static MountKind byName(String name) {
        for (MountKind kind : values()) if (kind.id().equals(name)) return kind;
        return RAVIROK;
    }
}
