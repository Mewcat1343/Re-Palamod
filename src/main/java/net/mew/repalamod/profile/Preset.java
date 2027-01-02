package net.mew.repalamod.profile;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * The versions of Paladium, each one with what the former had and something new. No published figures exist for the ore
 * rates of each version, so the ones below are choices of this mod: the older the version, the rarer the ores.
 */
public enum Preset {
    V8, V8_5, V9, V9_5, V10, V10_5, V11, V12, V13;

    /** What a new world gets when nobody opens the config panel: the whole mod. */
    public static final Preset LATEST = V13;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** As on the buttons: "V8.5". */
    public String label() {
        return name().replace('_', '.');
    }

    private boolean since(Preset version) {
        return ordinal() >= version.ordinal();
    }

    public Profile.Draft draft() {
        Profile.Draft draft = new Profile.Draft(id());
        draft.put(Toggle.MOUNTS, since(V8_5));
        // the corruption was the event of the ninth version, and left with it
        draft.put(Toggle.CORRUPTION, this == V9).put(Rate.CORRUPTED_ORE, this == V9 ? 1 : 0);
        draft.put(Toggle.MIXED_ENDIUM, since(V9));
        draft.put(Toggle.PETS, since(V9_5)).put(Toggle.CLICKER, since(V9_5)).put(Toggle.JOB_TOKENS, since(V9_5));
        draft.put(Toggle.ALIGNMENT, since(V10));
        for (Toggle toggle : new Toggle[] {Toggle.EXPEDITIONS, Toggle.GRADUAL_DUNGEONS, Toggle.DUNGEON_GEAR, Toggle.RUNES}) draft.put(toggle, since(V11));
        draft.put(Toggle.FALLENDOR, since(V13));
        if (since(V13)) draft.put(Toggle.ENDIUM_INVISIBILITY, false);
        if (this == V9) draft.put(Rate.TRIXIUM_ORE, 0.5).put(Rate.INVOKER_ORE, 0);
        if (since(V11)) draft.put(Rate.PALADIUM_ORE, 1.2).put(Rate.TREES, 1.5);
        else if (since(V10)) draft.put(Rate.PALADIUM_ORE, 1.1).put(Rate.TREES, 1.25);
        return draft;
    }

    /** Null for the settings changed by hand and for the versions of the former releases. */
    @Nullable
    public static Preset byId(String id) {
        for (Preset preset : values()) if (preset.id().equals(id)) return preset;
        return null;
    }
}
