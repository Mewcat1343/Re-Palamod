package net.mew.repalamod.profile;

import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * What a world can switch on or off. Presets start from the default state. Those without a {@link Topic} are not in the
 * config panel: the mod does not go without them, and only the worlds made before keep them off.
 */
public enum Toggle {
    // --- World -------------------------------------------------------------------------------------------------------
    /** The halls found in the world, one for each job. */
    EXPEDITIONS(Topic.DUNGEONS),
    /** Four sizes of dungeons, harder and richer one after the other. Without it they are all alike. */
    GRADUAL_DUNGEONS(Topic.DUNGEONS),
    /** Without dungeon gear or an Invoker Stone, one blow is enough in a dungeon. */
    DUNGEON_GEAR(Topic.DUNGEONS),
    /** The caves of Fallendor, their biomes and geodes, and the gear made for them. */
    FALLENDOR(Topic.LANDS),
    NATURAL_TREES(Topic.LANDS),
    /** The corrupted land that spreads from a block, in the far corners of the overworld. */
    CORRUPTION(Topic.HAPPENINGS, false),
    /** On a server only: a question in the chat from time to time, and money for the first right answer. */
    WORLD_EVENTS(Topic.HAPPENINGS, false),

    // --- Players -----------------------------------------------------------------------------------------------------
    /** Miner, farmer, hunter and alchemist. */
    JOBS(Topic.JOBS),
    /** The items of the job tables can only be crafted, used, worn and placed from their level on. */
    JOB_LOCKS(Topic.JOBS),
    /** Past the last step of the table, each level still gives money and metals. */
    JOB_ENDLESS_GIFTS(Topic.JOBS),
    /** Every three to five levels, one card to pick out of three. */
    JOB_TOKENS(Topic.JOBS),
    /** Money, the shop and the market between players. */
    ECONOMY(Topic.MONEY),
    BOUNTIES(Topic.MONEY),
    /** Three missions a day, in the menu. */
    QUESTS(Topic.REWARDS),
    /** Gifts to climb to each month. */
    SEASON_PASS(Topic.REWARDS, false),
    /** The little game of the menu. */
    CLICKER(Topic.REWARDS),
    /** The command /f: land, power and alliances. */
    FACTIONS(Topic.TOGETHER),
    /** Order against Chaos: two sides and the land they take. */
    ALIGNMENT(Topic.TOGETHER),
    /** /home, /spawn and /tpa. */
    TRAVEL(Topic.TOGETHER),

    // --- Fights ------------------------------------------------------------------------------------------------------
    /** What serves to raid and to defend a base: {@link #parent the settings that depend on it} and their items. */
    PILLAGE(Topic.RAIDS),
    /** Whether explosions break the blocks of claimed land. */
    CLAIM_EXPLOSIONS(Topic.RAIDS),
    /** After a blow between players: no command, and leaving the game is dying. */
    COMBAT_MODE(Topic.RAIDS),
    /** Single pieces of armour with a power, the jetpack, the invoker set and the truce of the tournament teams. */
    LEGENDARY_GEAR(Topic.GEAR),
    MIXED_ENDIUM(Topic.GEAR),
    ENDIUM_INVISIBILITY(Topic.GEAR),
    /** Runes set on the equipment. */
    RUNES(Topic.GEAR),
    /** Endium hearts: more health, for good. */
    HEARTS(Topic.GEAR),
    /** Figures of the official wiki for weapons, armour and tools. */
    RECENT_STATS(Topic.GEAR, false),

    // --- Items -------------------------------------------------------------------------------------------------------
    HAMMER_AREA(Topic.TOOLS),
    LUCKY_BLOCKS(Topic.TOOLS),
    /** The sail in the back of the players who glide. Paladium shows none. */
    GLIDER_SAIL(Topic.TOOLS, false),
    /** Snails, crabs and what they give to their owner. */
    PETS(Topic.COMPANIONS),
    /** Ravirok, Tedarok, Dancarok, their stable, and the elephants. */
    MOUNTS(Topic.COMPANIONS),
    /** What only exists on Paladium Bedrock: raw ores, nuggets, the experience, random and unstable ores, the prototype gear. */
    BEDROCK_CONTENT(Topic.OTHERS, false),
    /** Modded wood accepted by the vanilla crafting recipes. */
    MODDED_WOOD(Topic.OTHERS),
    /** Trees that the falling tree mods can cut, ores that the vein mining mods cannot. */
    MINI_MOD_COMPAT(Topic.OTHERS),

    // --- Not in the panel --------------------------------------------------------------------------------------------
    DYNAMITE(null), ENDIUM_DYNAMITE(null), SPECIAL_TNT(null), TRAP_OBSIDIANS(null), WITHER_GEMS(null),
    ARMOR_EFFECTS(null), SPECIAL_ARROWS(null), AMULETS(null), GADGETS(null), LEGENDARY_STONES(null), TOOL_MODIFIERS(null), BUILDER_WANDS(null), SEEDPLANTERS(null), POWER_STICKS(null),
    /** Cobblebreaker, Palamachine and crusher. */
    MACHINES(null),
    /** The guardian golem, its box and its kibbles. */
    GOLEMS(null),
    /** A second land made for mining, behind its gate. */
    MINING_WORLD(null),
    /** The bad air, the deep water and the heat of the caves of Fallendor. */
    CAVE_HAZARDS(null),
    /** Frames that lead from one place to another. */
    PORTALS(null),
    /** Tickets carried by the monsters at some dates. */
    SEASONS(null);

    /** The large parts of the config panel, in their order. */
    public enum Group { WORLD, PLAYERS, COMBAT, ITEMS }

    /** Settings that go together, with a line of text that says what about. */
    public enum Topic {
        DUNGEONS(Group.WORLD), LANDS(Group.WORLD), HAPPENINGS(Group.WORLD),
        JOBS(Group.PLAYERS), MONEY(Group.PLAYERS), REWARDS(Group.PLAYERS), TOGETHER(Group.PLAYERS),
        RAIDS(Group.COMBAT), GEAR(Group.COMBAT),
        TOOLS(Group.ITEMS), COMPANIONS(Group.ITEMS), OTHERS(Group.ITEMS);

        public final Group group;

        Topic(Group group) {
            this.group = group;
        }

        public List<Toggle> toggles() {
            return Arrays.stream(Toggle.values()).filter(toggle -> toggle.topic == this).toList();
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    @Nullable
    public final Topic topic;
    public final boolean onByDefault;

    Toggle(@Nullable Topic topic) {
        this(topic, true);
    }

    Toggle(@Nullable Topic topic, boolean onByDefault) {
        this.topic = topic;
        this.onByDefault = onByDefault;
    }

    /** Off whenever this other one is off. */
    @Nullable
    public Toggle parent() {
        return switch (this) {
            case DYNAMITE, ENDIUM_DYNAMITE, SPECIAL_TNT, TRAP_OBSIDIANS, WITHER_GEMS -> PILLAGE;
            default -> null;
        };
    }

    /** Settings that came after some worlds were made: those worlds had what they switch. */
    boolean isMissingMeansOn() {
        return this == FALLENDOR || this == PILLAGE || this == MIXED_ENDIUM;
    }

    /** These can change in a running world: nothing already built or generated depends on them. */
    public boolean isLive() {
        return this == GLIDER_SAIL || this == CORRUPTION || this == BEDROCK_CONTENT || this == MINI_MOD_COMPAT || this == DUNGEON_GEAR || this == JOB_LOCKS || this == JOB_ENDLESS_GIFTS || this == JOB_TOKENS;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
