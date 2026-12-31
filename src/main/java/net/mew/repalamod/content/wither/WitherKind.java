package net.mew.repalamod.content.wither;

import net.minecraft.world.entity.Entity;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** Temper of a Wither called with a gem. Kept in the entity, whose type stays the vanilla one. */
public enum WitherKind {
    NORMAL(300, 1.0F, 10), FUNNY(200, 0.5F, 5), PASSIVE(300, 1.0F, 10), THIRSTY(300, 1.0F, 300), PREDATOR(350, 1.5F, 600), SUPREME(600, 2.0F, 1200);

    private static final String TAG = "repalamod_wither_kind";

    public final double health;
    public final float damage;
    /** How long its gem stays in the receptacle, as on Paladium. */
    public final int seconds;

    WitherKind(double health, float damage, int seconds) {
        this.health = health;
        this.damage = damage;
        this.seconds = seconds;
    }

    public void mark(Entity wither) {
        wither.getPersistentData().putString(TAG, name());
    }

    /** Null for a Wither built the vanilla way. */
    @Nullable
    public static WitherKind of(@Nullable Entity entity) {
        if (entity == null) return null;
        String name = entity.getPersistentData().getString(TAG);
        for (WitherKind kind : values()) {
            if (kind.name().equals(name)) return kind;
        }
        return null;
    }

    public String translationKey() {
        return "wither.repalamod." + name().toLowerCase(Locale.ROOT);
    }
}
