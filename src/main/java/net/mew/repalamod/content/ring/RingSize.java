package net.mew.repalamod.content.ring;

public enum RingSize {
    SMALL(420, 400), MEDIUM(1200, 1000), BIG(3400, 3200);

    public final int durability;
    /** Used with {@link net.mew.repalamod.material.RecentStats}. */
    public final int recentDurability;

    RingSize(int durability, int recentDurability) {
        this.durability = durability;
        this.recentDurability = recentDurability;
    }
}
