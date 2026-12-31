package net.mew.repalamod.content.expedition;

import java.util.Locale;

public enum RoomKind {
    /** Waves of monsters. */
    CLASSIC(75),
    /** One champion and its followers. */
    MINIBOSS(75),
    /** Lamps to light, or tones to repeat. */
    PUZZLE(50),
    /** A power for the rest of the expedition, one of three. */
    BOOST(15),
    /** Care, powers and lives against shards. */
    MERCHANT(0),
    /** A guardian: the last room. */
    BOSS(150);

    /** Seconds a good team needs. */
    public final int par;

    RoomKind(int par) {
        this.par = par;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
