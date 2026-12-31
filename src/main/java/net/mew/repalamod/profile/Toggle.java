package net.mew.repalamod.profile;

import java.util.Locale;

/** What a world can switch on or off. Presets start from the default state. */
public enum Toggle {
    HAMMER_AREA(Group.ITEMS), ARMOR_EFFECTS(Group.COMBAT), ENDIUM_INVISIBILITY(Group.COMBAT), DYNAMITE(Group.COMBAT), ENDIUM_DYNAMITE(Group.COMBAT), SPECIAL_TNT(Group.COMBAT),
    TRAP_OBSIDIANS(Group.COMBAT), SPECIAL_ARROWS(Group.COMBAT), AMULETS(Group.COMBAT),
    LUCKY_BLOCKS(Group.ITEMS), GADGETS(Group.ITEMS), LEGENDARY_STONES(Group.ITEMS), WITHER_GEMS(Group.ITEMS),
    /** Single pieces of armour with a power, the jetpack, the invoker set and the truce of the tournament teams. */
    LEGENDARY_GEAR(Group.COMBAT),
    TOOL_MODIFIERS(Group.ITEMS), BUILDER_WANDS(Group.ITEMS), SEEDPLANTERS(Group.ITEMS), POWER_STICKS(Group.ITEMS), NATURAL_TREES(Group.WORLD),
    /** Cobblebreaker, Palamachine and crusher. */
    MACHINES(Group.ITEMS),
    /** Miner, farmer, hunter and alchemist. */
    JOBS(Group.PLAYERS),
    /** The items of the job tables can only be crafted, used, worn and placed from their level on. */
    JOB_LOCKS(Group.PLAYERS),
    /** Past the last step of the table, each level still gives money and metals. */
    JOB_ENDLESS_GIFTS(Group.PLAYERS),
    /** Rooms explored in a team, through a gate. */
    EXPEDITIONS(Group.WORLD),
    /** Four sizes of dungeons, harder and richer one after the other. Without it they are all alike. */
    GRADUAL_DUNGEONS(Group.WORLD),
    /** Without dungeon gear or an Invoker Stone, one blow is enough in a dungeon. */
    DUNGEON_GEAR(Group.WORLD),
    /** Camps to conquer, alone or with a faction. */
    OUTPOSTS(Group.WORLD),
    /** Crates, meteorites, hills, totems and eggs, announced to everybody. */
    WORLD_EVENTS(Group.WORLD),
    /** The corruption falls on the overworld: bad air at night, corrupted monsters, and Voragos. */
    CORRUPTION(Group.WORLD, false),
    /** What only exists on Paladium Bedrock: raw ores, nuggets, the experience, random and unstable ores, the prototype gear. */
    BEDROCK_CONTENT(Group.WORLD, false),
    /** Trees that the falling tree mods can cut, ores that the vein mining mods cannot. */
    MINI_MOD_COMPAT(Group.ITEMS),
    /** A second land made for mining, behind its gate. */
    MINING_WORLD(Group.WORLD),
    /** Frames that lead from one place to another. */
    PORTALS(Group.WORLD),
    /** Runes set on the equipment. */
    RUNES(Group.COMBAT),
    /** Missions written on parchments. */
    CONTRACTS(Group.PLAYERS),
    /** Three missions a day, in the menu. */
    QUESTS(Group.PLAYERS),
    /** Gifts to climb to each month. */
    SEASON_PASS(Group.PLAYERS),
    /** Money, the shop and the market between players. */
    ECONOMY(Group.PLAYERS),
    BOUNTIES(Group.PLAYERS),
    /** The little game of the menu. */
    CLICKER(Group.PLAYERS),
    /** The command /f: land, power and alliances. */
    FACTIONS(Group.PLAYERS),
    /** /home, /spawn and /tpa. */
    TRAVEL(Group.PLAYERS),
    /** After a blow between players: no command, and leaving the game is dying. */
    COMBAT_MODE(Group.PLAYERS),
    /** Whether explosions break the blocks of claimed land. */
    CLAIM_EXPLOSIONS(Group.PLAYERS),
    /** Voragos, called with its key. */
    BOSSES(Group.WORLD),
    /** The sail in the back of the players who glide. Paladium shows none. */
    GLIDER_SAIL(Group.ITEMS, false),
    /** Snails, crabs and what they give to their owner. */
    PETS(Group.ITEMS),
    /** The bad air, the deep water and the heat of the caves of Fallendor. */
    CAVE_HAZARDS(Group.WORLD),
    /** Ravirok, Tedarok, Dancarok, their stable, and the elephants. */
    MOUNTS(Group.ITEMS),
    /** The guardian golem, its box and its kibbles. */
    GOLEMS(Group.ITEMS),
    /** Endium hearts: more health, for good. */
    HEARTS(Group.COMBAT),
    /** Tickets carried by the monsters at some dates. */
    SEASONS(Group.WORLD),
    /** Modded wood accepted by the vanilla crafting recipes. */
    MODDED_WOOD(Group.ITEMS),
    /** Figures of the official wiki for weapons, armour and tools. */
    RECENT_STATS(Group.COMBAT, false);

    /** Only sorts the list of the config panel. */
    public enum Group { COMBAT, ITEMS, WORLD, PLAYERS }

    public final Group group;
    public final boolean onByDefault;

    Toggle(Group group) {
        this(group, true);
    }

    Toggle(Group group, boolean onByDefault) {
        this.group = group;
        this.onByDefault = onByDefault;
    }

    /** These can change in a running world: nothing already built or generated depends on them. */
    public boolean isLive() {
        return this == GLIDER_SAIL || this == CORRUPTION || this == BEDROCK_CONTENT || this == MINI_MOD_COMPAT || this == DUNGEON_GEAR || this == JOB_LOCKS || this == JOB_ENDLESS_GIFTS;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
