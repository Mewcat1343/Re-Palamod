package net.mew.repalamod.content.expedition;

import java.util.Locale;

public enum Rank {
    D(0), C(40), B(58), A(74), S(88), S_PLUS(97);

    private final int from;

    Rank(int from) {
        this.from = from;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Rank of(double score) {
        Rank rank = D;
        for (Rank each : values()) if (score >= each.from) rank = each;
        return rank;
    }
}
