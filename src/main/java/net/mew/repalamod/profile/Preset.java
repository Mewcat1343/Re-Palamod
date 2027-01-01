package net.mew.repalamod.profile;

import java.util.Locale;

/**
 * Ready-made settings. No published figures exist for the ore rates of each version, so the ones below are choices of
 * this mod: the older the version, the rarer the ores and the fewer the features.
 */
public enum Preset {
    V4, CLASSIC, V9, V10, V11, V13, CURRENT;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Profile.Draft draft() {
        Profile.Draft draft = new Profile.Draft(id());
        // the caves of Fallendor came with the thirteenth version
        draft.put(Toggle.FALLENDOR, ordinal() >= V13.ordinal());
        switch (this) {
            case V4 -> {
                for (Toggle toggle : new Toggle[] {Toggle.TOOL_MODIFIERS, Toggle.BUILDER_WANDS, Toggle.ENDIUM_DYNAMITE, Toggle.NATURAL_TREES,
                        Toggle.JOBS, Toggle.EXPEDITIONS, Toggle.MINING_WORLD, Toggle.BOUNTIES, Toggle.SEASON_PASS, Toggle.CLICKER, Toggle.PORTALS, Toggle.RUNES, Toggle.CONTRACTS, Toggle.QUESTS, Toggle.LEGENDARY_GEAR, Toggle.PETS, Toggle.MOUNTS, Toggle.GOLEMS, Toggle.HEARTS}) {
                    draft.put(toggle, false);
                }
                draft.put(Rate.PALADIUM_ORE, 0.6).put(Rate.TITANE_ORE, 0.8).put(Rate.GREEN_PALADIUM_ORE, 0)
                        .put(Rate.TRIXIUM_ORE, 0).put(Rate.INVOKER_ORE, 0).put(Rate.CORRUPTED_ORE, 0).put(Rate.UNSTABLE_ORE, 0).put(Rate.FURNACE_SPEED, 0.75);
            }
            case CLASSIC -> draft.put(Rate.CORRUPTED_ORE, 0); // the corruption came later
            case V9 -> draft.put(Rate.TRIXIUM_ORE, 0.5).put(Rate.INVOKER_ORE, 0).put(Toggle.CORRUPTION, true);
            case V10 -> draft.put(Rate.PALADIUM_ORE, 1.1).put(Rate.TREES, 1.25);
            case V11 -> draft.put(Rate.PALADIUM_ORE, 1.2).put(Rate.TREES, 1.5).put(Toggle.ENDIUM_DYNAMITE, false);
            case V13 -> draft.put(Rate.PALADIUM_ORE, 1.2).put(Rate.TREES, 1.5).put(Toggle.ENDIUM_DYNAMITE, false).put(Toggle.ENDIUM_INVISIBILITY, false);
            case CURRENT -> draft.put(Rate.PALADIUM_ORE, 1.25).put(Rate.TREES, 1.5)
                    .put(Toggle.ENDIUM_DYNAMITE, false).put(Toggle.ENDIUM_INVISIBILITY, false).put(Toggle.RECENT_STATS, true);
        }
        return draft;
    }

    public static Preset byId(String id) {
        for (Preset preset : values()) {
            if (preset.id().equals(id)) return preset;
        }
        return CLASSIC;
    }
}
