package net.mew.repalamod.content.wither;

import net.minecraft.world.entity.Entity;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** Temper of a Wither called with a gem. Kept in the entity, whose type stays the vanilla one. */
public enum WitherKind {
    NORMAL(300, 1.0F), FUNNY(200, 0.5F), PASSIVE(300, 1.0F), THIRSTY(300, 1.0F), PREDATOR(350, 1.5F), SUPREME(600, 2.0F);

    private static final String TAG = "repalamod_wither_kind";

    public final double health;
    public final float damage;

    WitherKind(double health, float damage) {
        this.health = health;
        this.damage = damage;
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
