package net.mew.repalamod.content.boss;

import net.minecraft.world.BossEvent.BossBarColor;

import java.util.List;
import java.util.Locale;

/** The guardians called with their key. Original creations of this mod, themed after the colours of the keys. */
public enum BossKind {
    MANELIOS(350, 9, BossBarColor.BLUE), NIMBRIA(300, 8, BossBarColor.PURPLE), TALIKUS(400, 8, BossBarColor.GREEN), VITALYS(350, 10, BossBarColor.RED),
    /** The lord of the corrupted land, called only there. Stronger than the four others. */
    VORAGOS(550, 12, BossBarColor.PINK);

    /** Those of the sanctuaries and of the expeditions. */
    public static final List<BossKind> GUARDIANS = List.of(MANELIOS, NIMBRIA, TALIKUS, VITALYS);

    public final double health, damage;
    public final BossBarColor bar;

    BossKind(double health, double damage, BossBarColor bar) {
        this.health = health;
        this.damage = damage;
        this.bar = bar;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
