package net.mew.repalamod.content.rune;

import net.mew.repalamod.content.boss.BossKind;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * The statistics of the RPG profile of Paladium that a rune can raise, in points. The wiki gives their names, not what a
 * point is worth: those figures are choices of this mod.
 */
public enum RuneStat {
    /** Half a heart. */
    MAX_HEALTH(1, () -> Attributes.MAX_HEALTH),
    /** A quarter of a heart more at each beat, one beat every ten seconds. */
    HEALTH_REGENERATION(0.5, null),
    /** A fifth more beats. */
    HEALTH_REGENERATION_SPEED(0.2, null),
    /** One hundredth less from every blow. */
    RESISTANCE(0.01, null),
    TALIKUS_RESISTANCE(0.03, null), MANELIOS_RESISTANCE(0.03, null), VITALYS_RESISTANCE(0.03, null), NIMBRIA_RESISTANCE(0.03, null),
    DAMAGE(0.25, () -> Attributes.ATTACK_DAMAGE),
    /** Chance to avoid a blow. */
    DODGE(0.01, null),
    /** Chance to strike half as hard again. */
    CRITICAL(0.01, null);

    public final double worth;
    /** Null when it is worked out in {@link Runes}. */
    @Nullable
    public final Supplier<Attribute> attribute;

    RuneStat(double worth, @Nullable Supplier<Attribute> attribute) {
        this.worth = worth;
        this.attribute = attribute;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    static RuneStat byId(String id) {
        for (RuneStat stat : values()) if (stat.id().equals(id)) return stat;
        return null;
    }

    @Nullable
    static RuneStat against(BossKind kind) {
        return byId(kind.name().toLowerCase(Locale.ROOT) + "_resistance");
    }
}
