package net.mew.repalamod.config;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class ProfileDraft {
    public static volatile ProfileDraft pending;

    public String era = ProfileSchema.ERA_CLASSIC;
    public final Set<String> modules = new LinkedHashSet<>();
    public final Map<String, Double> numbers = new HashMap<>();
}