package net.mew.repalamod.profile;

import java.util.List;
import java.util.Locale;

/** Settings of a world with more than two answers. The first one is the default. */
public enum Choice {
    /** Where the jobs stop: at the twenty levels of the Bedrock server, at a hundred, or never. */
    JOB_LEVELS("twenty", "hundred", "endless");

    public final List<String> values;

    Choice(String... values) {
        this.values = List.of(values);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
