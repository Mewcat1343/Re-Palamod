package net.mew.repalamod.ring;

public enum RingSize {
    SMALL(420), MEDIUM(1200), BIG(3400);

    public final int durability;

    RingSize(int durability) {
        this.durability = durability;
    }
}