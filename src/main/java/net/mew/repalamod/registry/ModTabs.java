package net.mew.repalamod.registry;

import java.util.function.Supplier;
import javax.annotation.Nullable;
import java.util.function.Consumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.flag.FeatureFlagSet;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.content.bedrock.BedrockContent;
import net.mew.repalamod.RepalamodMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.stream.Stream;

@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RepalamodMod.MODID);

    /** The metals, what they make, and the machines. */
    private static final List<RegistryObject<? extends ItemLike>> PALADIUM = List.of(
            // Ores
            ModBlocks.AMETHYST_ORE, ModBlocks.DEEPSLATE_AMETHYST_ORE, ModBlocks.TITANE_ORE, ModBlocks.DEEPSLATE_TITANE_ORE, ModBlocks.PALADIUM_ORE,
            ModBlocks.DEEPSLATE_PALADIUM_ORE, ModBlocks.GREEN_PALADIUM_ORE, ModBlocks.DEEPSLATE_GREEN_PALADIUM_ORE, ModBlocks.FINDIUM_ORE,
            ModBlocks.DEEPSLATE_FINDIUM_ORE, ModBlocks.TRIXIUM_ORE, ModBlocks.INVOKER_ORE, ModBlocks.ENDIUM_FRAGMENT_ORE, ModBlocks.DEEPSLATE_ENDIUM_FRAGMENT_ORE,
            ModBlocks.CORRUPTED_ORE, ModBlocks.AMETHYST_NUGGET_ORE, ModBlocks.TITANE_NUGGET_ORE, ModBlocks.PALADIUM_NUGGET_ORE,
            ModBlocks.GREEN_PALADIUM_NUGGET_ORE, ModBlocks.DEEPSLATE_AMETHYST_NUGGET_ORE, ModBlocks.DEEPSLATE_TITANE_NUGGET_ORE,
            ModBlocks.DEEPSLATE_PALADIUM_NUGGET_ORE, ModBlocks.DEEPSLATE_GREEN_PALADIUM_NUGGET_ORE, ModBlocks.XP_ORE, ModBlocks.DEEPSLATE_XP_ORE,
            ModBlocks.DEEPSLATE_RANDOM_ORE, ModBlocks.UNSTABLE_ORE,
            // Metals and gems
            ModItems.AMETHYST_INGOT, ModItems.TITANE_INGOT, ModItems.PALADIUM_INGOT, ModItems.GREEN_PALADIUM_INGOT, ModItems.ENDIUM_INGOT,
            ModItems.MIXED_ENDIUM_INGOT, ModItems.FINDIUM, ModItems.TRIXIUM, ModItems.INVOKER_STONE, ModItems.SYMBIOTIUM, ModItems.ENDIUM_FRAGMENT,
            ModItems.ENDIUM_PARTICLE, ModItems.ENDIUM_NUGGET, ModItems.IRON_PARTICLES, ModItems.COPPER_PARTICLES, ModItems.GOLD_PARTICLES,
            ModItems.EMERALD_PARTICLES, ModItems.DIAMOND_PARTICLES, ModItems.AMETHYST_PARTICLES, ModItems.TITANE_PARTICLES, ModItems.PALADIUM_PARTICLES, ModItems.GREEN_PALADIUM_PARTICLES,
            ModItems.AMETHYST_NUGGET, ModItems.TITANE_NUGGET, ModItems.PALADIUM_NUGGET, ModItems.GREEN_PALADIUM_NUGGET, ModItems.INVOKER_NUGGET,
            ModItems.RAW_AMETHYST, ModItems.RAW_TITANE, ModItems.RAW_PALADIUM, ModItems.RAW_GREEN_PALADIUM, ModItems.RAW_INVOKER_STONE,
            ModItems.RAW_AMETHYST_NUGGET, ModItems.RAW_TITANE_NUGGET, ModItems.RAW_PALADIUM_NUGGET, ModItems.RAW_GREEN_PALADIUM_NUGGET,
            ModItems.RAW_INVOKER_STONE_NUGGET, ModItems.COMPRESSED_AMETHYST, ModItems.COMPRESSED_TITANE, ModItems.COMPRESSED_PALADIUM,
            ModItems.COMPRESSED_GREEN_PALADIUM, ModItems.COMPRESSED_ENDIUM,
            // Blocks of metal
            ModBlocks.AMETHYST_SET.block(), ModBlocks.AMETHYST_SET.stairs(), ModBlocks.AMETHYST_SET.slab(), ModBlocks.TITANE_SET.block(),
            ModBlocks.TITANE_SET.stairs(), ModBlocks.TITANE_SET.slab(), ModBlocks.PALADIUM_SET.block(), ModBlocks.PALADIUM_SET.stairs(),
            ModBlocks.PALADIUM_SET.slab(), ModBlocks.GREEN_PALADIUM_SET.block(), ModBlocks.GREEN_PALADIUM_SET.stairs(), ModBlocks.GREEN_PALADIUM_SET.slab(),
            ModBlocks.ENDIUM_SET.block(), ModBlocks.ENDIUM_SET.stairs(), ModBlocks.ENDIUM_SET.slab(), ModBlocks.FINDIUM_SET.block(),
            ModBlocks.FINDIUM_SET.stairs(), ModBlocks.FINDIUM_SET.slab(), ModBlocks.TRIXIUM_BLOCK, ModBlocks.CORRUPTED_BLOCK, ModBlocks.PURIFICATION_TABLE, ModBlocks.FERTILITY_TOTEM, ModBlocks.CAVEBLOCK,
            ModBlocks.ENDIUM_CAVE_BLOCK,
            // Parts
            ModItems.COPPER_STICK, ModItems.IRON_STICK, ModItems.GOLDEN_STICK, ModItems.AMETHYST_STICK, ModItems.TITANE_STICK, ModItems.PALADIUM_STICK,
            ModItems.DIAMOND_STRING, ModItems.SOCKET, ModItems.GOLD_MIXED_COAL, ModItems.AMETHYST_COAL,
            ModItems.TITANE_COAL, ModItems.PALADIUM_COAL, ModItems.PALADIUM_HEART, ModItems.ENDIUM_HEART, ModItems.ENDIUM_BATTERY,
            ModItems.MOON_PIECE, ModItems.WITHER_DUST, ModItems.BLOCK_PATTERN, ModItems.INGOT_PATTERN, ModItems.SWORD_PATTERN, ModItems.BROADSWORD_PATTERN,
            ModItems.FASTSWORD_PATTERN, ModItems.PICKAXE_PATTERN, ModItems.AXE_PATTERN, ModItems.SHOVEL_PATTERN, ModItems.RADIUS_HOE_PATTERN,
            ModItems.HAMMER_PATTERN, ModItems.EXCAVATOR_PATTERN,
           
            ModItems.PALADIUM_SWORD_HEAD,
            ModItems.PALADIUM_BROADSWORD_HEAD, ModItems.PALADIUM_FASTSWORD_HEAD, ModItems.PALADIUM_PICKAXE_HEAD, ModItems.PALADIUM_AXE_HEAD,
            ModItems.PALADIUM_SHOVEL_HEAD, ModItems.PALADIUM_HOE_HEAD, ModItems.PALADIUM_HAMMER_HEAD, ModItems.PALADIUM_EXCAVATOR_HEAD,
            ModItems.GREEN_PALADIUM_SWORD_HEAD, ModItems.GREEN_PALADIUM_BROADSWORD_HEAD, ModItems.GREEN_PALADIUM_FASTSWORD_HEAD,
            ModItems.GREEN_PALADIUM_PICKAXE_HEAD, ModItems.GREEN_PALADIUM_AXE_HEAD, ModItems.GREEN_PALADIUM_SHOVEL_HEAD, ModItems.GREEN_PALADIUM_HOE_HEAD,
            ModItems.GREEN_PALADIUM_HAMMER_HEAD, ModItems.GREEN_PALADIUM_EXCAVATOR_HEAD,
            // Machines
            ModBlocks.PALADIUM_FURNACE, ModItems.FURNACE_UPGRADE, ModBlocks.GRINDER_BLOCK, ModBlocks.GRINDER_FRAME_BLOCK, ModBlocks.GRINDER_CASING_BLOCK,
            ModBlocks.PALAMACHINE, ModBlocks.COBBLEBREAKER, ModItems.AMETHYST_COBBLEBREAKER_UPGRADE, ModItems.TITANE_COBBLEBREAKER_UPGRADE,
            ModItems.PALADIUM_COBBLEBREAKER_UPGRADE, ModBlocks.CRUSHER, ModBlocks.AMETHYST_ANVIL, ModBlocks.TITANE_ANVIL, ModBlocks.PALADIUM_ANVIL,
            ModBlocks.PALADIUM_HOPPER, ModBlocks.AMETHYST_CHEST, ModBlocks.TITANE_CHEST, ModBlocks.PALADIUM_CHEST, ModBlocks.GREEN_PALADIUM_CHEST,
            ModBlocks.ENDIUM_CHEST, ModBlocks.GOLDEN_TANK, ModBlocks.AMETHYST_TANK, ModBlocks.TITANE_TANK,
            ModBlocks.PALADIUM_TANK, ModBlocks.MYSTICAL_BOOKSHELF, ModBlocks.ELEVATOR,
            ModBlocks.BROKEN_SPAWNER, ModBlocks.AMETHYST_SPAWNER, ModBlocks.TITANE_SPAWNER, ModBlocks.PALADIUM_SPAWNER, ModBlocks.ENDIUM_SPAWNER,
            // Tools and weapons, one metal after the other
            ModItems.AMETHYST_SWORD, ModItems.AMETHYST_BROADSWORD, ModItems.AMETHYST_FASTSWORD, ModItems.AMETHYST_PICKAXE, ModItems.AMETHYST_AXE,
            ModItems.AMETHYST_SHOVEL, ModItems.AMETHYST_RADIUS_HOE, ModItems.AMETHYST_HAMMER, ModItems.AMETHYST_EXCAVATOR, ModItems.AMETHYST_BUILDER_WAND,
            ModItems.AMETHYST_SEEDPLANTER, ModItems.TITANE_SWORD, ModItems.TITANE_BROADSWORD, ModItems.TITANE_FASTSWORD, ModItems.TITANE_PICKAXE,
            ModItems.TITANE_AXE, ModItems.TITANE_SHOVEL, ModItems.TITANE_RADIUS_HOE, ModItems.TITANE_HAMMER, ModItems.TITANE_EXCAVATOR,
            ModItems.TITANE_BUILDER_WAND, ModItems.TITANE_SEEDPLANTER, ModItems.PALADIUM_SWORD, ModItems.PALADIUM_BROADSWORD, ModItems.PALADIUM_FASTSWORD,
            ModItems.PALADIUM_PICKAXE, ModItems.PALADIUM_AXE, ModItems.PALADIUM_SHOVEL, ModItems.PALADIUM_RADIUS_HOE, ModItems.PALADIUM_HAMMER,
            ModItems.PALADIUM_EXCAVATOR, ModItems.PALADIUM_BOW, ModItems.PALADIUM_FISHING_ROD, ModItems.PALADIUM_BUILDER_WAND, ModItems.PALADIUM_SEEDPLANTER,
            ModItems.GREEN_PALADIUM_SWORD, ModItems.GREEN_PALADIUM_BROADSWORD, ModItems.GREEN_PALADIUM_FASTSWORD, ModItems.GREEN_PALADIUM_PICKAXE,
            ModItems.GREEN_PALADIUM_AXE, ModItems.GREEN_PALADIUM_SHOVEL, ModItems.GREEN_PALADIUM_RADIUS_HOE, ModItems.GREEN_PALADIUM_HAMMER,
            ModItems.GREEN_PALADIUM_EXCAVATOR, ModItems.GREEN_PALADIUM_BUILDER_WAND, ModItems.GREEN_PALADIUM_SEEDPLANTER, ModItems.ENDIUM_SWORD,
            ModItems.ENDIUM_PICKAXE, ModItems.ENDIUM_AXE, ModItems.ENDIUM_SHOVEL, ModItems.ENDIUM_RADIUS_HOE, ModItems.ENDIUM_FISHING_ROD,
            ModItems.ENDIUM_BUILDER_WAND, ModItems.ENDIUM_SEEDPLANTER, ModItems.GOD_PICKAXE, ModItems.GOD_SMELT_UPGRADE, ModItems.GOD_WIDE_UPGRADE,
            ModItems.OBSIDIAN_PICKAXE, ModItems.DAMAGE_MODIFIER, ModItems.FLAME_MODIFIER, ModItems.KNOCKBACK_MODIFIER, ModItems.SPEED_MODIFIER,
            ModItems.SMELT_MODIFIER, ModItems.FORTUNE_MODIFIER, ModItems.AUTO_REPAIR_MODIFIER, ModItems.MORE_UPGRADE_MODIFIER, ModItems.TOURNAMENT_BLUE_SWORD,
            ModItems.TOURNAMENT_RED_SWORD,
            // Armour
            ModItems.AMETHYST_ARMOR_HELMET, ModItems.AMETHYST_ARMOR_CHESTPLATE, ModItems.AMETHYST_ARMOR_LEGGINGS, ModItems.AMETHYST_ARMOR_BOOTS,
            ModItems.TITANE_ARMOR_HELMET, ModItems.TITANE_ARMOR_CHESTPLATE, ModItems.TITANE_ARMOR_LEGGINGS, ModItems.TITANE_ARMOR_BOOTS, ModItems.PALADIUM_HELMET,
            ModItems.PALADIUM_CHESTPLATE, ModItems.PALADIUM_LEGGINGS, ModItems.PALADIUM_BOOTS, ModItems.GREEN_PALADIUM_HELMET, ModItems.GREEN_PALADIUM_CHESTPLATE,
            ModItems.GREEN_PALADIUM_LEGGINGS, ModItems.GREEN_PALADIUM_BOOTS, ModItems.ENDIUM_HELMET, ModItems.ENDIUM_CHESTPLATE, ModItems.ENDIUM_LEGGINGS,
            ModItems.ENDIUM_BOOTS, ModItems.MIXED_ENDIUM_HELMET, ModItems.MIXED_ENDIUM_CHESTPLATE, ModItems.MIXED_ENDIUM_LEGGINGS, ModItems.MIXED_ENDIUM_BOOTS,
            ModItems.INVOKER_HELMET, ModItems.INVOKER_CHESTPLATE, ModItems.INVOKER_LEGGINGS, ModItems.INVOKER_BOOTS, ModItems.ANTIQUE_HELMET,
            ModItems.ANTIQUE_CHESTPLATE, ModItems.ANTIQUE_LEGGINGS, ModItems.ANTIQUE_BOOTS, ModItems.SYMBIOTIC_ARMOR_HELMET, ModItems.SYMBIOTIC_ARMOR_CHESTPLATE,
            ModItems.SYMBIOTIC_ARMOR_LEGGINGS, ModItems.SYMBIOTIC_ARMOR_BOOTS, ModItems.TOURNAMENT_BLUE_HELMET, ModItems.TOURNAMENT_BLUE_CHESTPLATE,
            ModItems.TOURNAMENT_BLUE_LEGGINGS, ModItems.TOURNAMENT_BLUE_BOOTS, ModItems.TOURNAMENT_RED_HELMET, ModItems.TOURNAMENT_RED_CHESTPLATE,
            ModItems.TOURNAMENT_RED_LEGGINGS, ModItems.TOURNAMENT_RED_BOOTS,
            ModItems.ORDER_HELMET, ModItems.ORDER_CHESTPLATE, ModItems.ORDER_LEGGINGS, ModItems.ORDER_BOOTS, ModItems.CHAOS_HELMET, ModItems.CHAOS_CHESTPLATE, ModItems.CHAOS_LEGGINGS, ModItems.CHAOS_BOOTS,
            ModItems.ORDER_VS_CHAOS_BOOK, ModItems.ORDER_NEXUS_SHARD, ModItems.CHAOS_NEXUS_SHARD, ModBlocks.ORDER_NEXUS, ModBlocks.CHAOS_NEXUS, ModBlocks.ORDER_BANNER, ModBlocks.CHAOS_BANNER,
            ModBlocks.ORDER_SMALL_BANNER, ModBlocks.CHAOS_SMALL_BANNER, ModBlocks.ORDER_FOUNTAIN, ModBlocks.CHAOS_GENERATOR, ModBlocks.CHAOS_TUBES,
            ModItems.PROTO_PALADIUM_HELMET, ModItems.PROTO_PALADIUM_CHESTPLATE,
            ModItems.PROTO_PALADIUM_LEGGINGS, ModItems.PROTO_PALADIUM_BOOTS, ModItems.PROTO_GREEN_PALADIUM_HELMET, ModItems.PROTO_GREEN_PALADIUM_CHESTPLATE,
            ModItems.PROTO_GREEN_PALADIUM_LEGGINGS, ModItems.PROTO_GREEN_PALADIUM_BOOTS, ModItems.HOOD_HELMET, ModItems.SCUBA_HELMET, ModItems.SLIMY_HELMET,
            ModItems.JUMP_CHEST, ModItems.TRAVEL_LEGGINGS, ModItems.TRAVEL_BOOTS, ModItems.ROLLER_SKATES, ModItems.HANG_GLIDER, ModItems.WING,
            // Rings, amulets and bags
            ModItems.AMETHYST_SMALL_RING, ModItems.AMETHYST_MEDIUM_RING, ModItems.AMETHYST_BIG_RING, ModItems.TITANE_SMALL_RING, ModItems.TITANE_MEDIUM_RING,
            ModItems.TITANE_BIG_RING, ModItems.PALADIUM_SMALL_RING, ModItems.PALADIUM_MEDIUM_RING, ModItems.PALADIUM_BIG_RING, ModItems.GREEN_PALADIUM_SMALL_RING,
            ModItems.GREEN_PALADIUM_MEDIUM_RING, ModItems.GREEN_PALADIUM_BIG_RING, ModItems.ENDIUM_SMALL_RING, ModItems.ENDIUM_MEDIUM_RING,
            ModItems.ENDIUM_BIG_RING, ModItems.DISCRETION_AMULET, ModItems.VOYANCE_AMULET, ModItems.COMBAT_AMULET, ModItems.MAGMA_AMULET, ModItems.HUNTER_AMULET,
            ModItems.DUNGEON_LEATHER_BACKPACK, ModItems.DUNGEON_ROBUST_BACKPACK, ModItems.DUNGEON_EXPERT_BACKPACK, ModItems.LEATHER_BACKPACK, ModItems.AMETHYST_BACKPACK, ModItems.TITANE_BACKPACK, ModItems.PALADIUM_BACKPACK, ModItems.GREEN_PALADIUM_BACKPACK,
            ModItems.ENDIUM_BACKPACK, ModItems.KEYRING,
            // Sticks, orbs and stones
            ModItems.SPEED_STICK, ModItems.STRENGTH_STICK, ModItems.JUMP_STICK, ModItems.HEAL_STICK, ModItems.DAMAGE_STICK, ModItems.TELEPORTATION_STICK,
            ModItems.HYPERJUMP_STICK, ModItems.STICK_OF_THE_GODS, ModItems.SPEED_ORB, ModItems.JUMP_ORB, ModItems.HEAL_ORB, ModItems.STRENGTH_ORB,
            ModItems.KNOCKBACK_ORB, ModItems.LEGENDARY_STONE_OF_CHAOS, ModItems.LEGENDARY_STONE_OF_FORTUNE, ModItems.LEGENDARY_STONE_OF_TELEPORTATION,
            ModItems.LEGENDARY_STONE_OF_JOBS, ModItems.LEGENDARY_STONE_OF_POWER, ModItems.LEGENDARY_STONE_OF_INVISIBILITY, ModItems.LEGENDARY_STONE_RANDOM,
            ModItems.VOIDSTONE, ModItems.MINAGE_VOIDSTONE, ModItems.MAGNET, ModItems.MAGICAL_TOOL, ModItems.EXTRAPOLATED_BUCKET, ModItems.AMETHYST_COMPASS,
            ModItems.TITANE_COMPASS, ModItems.PALADIUM_COMPASS, ModItems.ENDIUM_COMPASS, ModItems.SPAWNER_FINDER, ModItems.ENDIUM_NAMETAG,
            ModItems.INFINITE_GAUNTLET,
            // Food and potions
            ModItems.PALA_APPLE, ModItems.XP_BERRY, ModItems.CHOCOLATE_MILK, ModItems.PREMIUM_XP_BOTTLE, ModItems.DOUBLE_XP_POTION, ModItems.CRAZY_MINER_POTION,
            ModItems.POWER_POTION, ModItems.LIGHTNING_POTION, ModItems.CORRUPTION_IMMUNITY_POTION, ModItems.MINER_XP_BOTTLE, ModItems.FARMER_XP_BOTTLE,
            ModItems.HUNTER_XP_BOTTLE, ModItems.ALCHEMIST_XP_BOTTLE,
            // Dungeons, land and events
            ModItems.NIMBRIA_KEY, ModItems.TALIKUS_KEY, ModItems.VITALYS_KEY, ModItems.MANELIOS_KEY, ModItems.COMMON_RUNE_FRAGMENT,
            ModItems.RARE_RUNE_FRAGMENT, ModItems.COMMON_RUNE, ModItems.RARE_RUNE, ModItems.EPIC_RUNE, ModItems.LEGENDARY_RUNE, ModBlocks.EXPEDITION_GATE, ModBlocks.DUNGEON_CHEST, ModBlocks.DUNGEON_BARS,
            ModItems.AMETHYST_KEY, ModItems.TITANE_KEY, ModItems.PALADIUM_KEY, ModItems.ENDIUM_KEY,
            // Caves of Fallendor
            ModItems.GAS_MASK, ModItems.FILTER, ModItems.DIVING_HELMET, ModItems.DIVING_CHESTPLATE, ModItems.DIVING_LEGGINGS, ModItems.DIVING_BOOTS, ModItems.OXYGEN_BOTTLE,
            ModItems.THERMAL_HELMET, ModItems.THERMAL_CHESTPLATE, ModItems.THERMAL_LEGGINGS, ModItems.THERMAL_BOOTS, ModItems.COOLANT_CELL, ModBlocks.GEODE_CRACKER, ModBlocks.GEODE_CRUSHER, ModItems.PRODUCTION_MODULE, ModItems.STORAGE_MODULE, ModItems.LOOT_MODULE, ModBlocks.CAVE_CHEST,
            ModItems.COMMON_GEODE, ModItems.RARE_GEODE, ModItems.EPIC_GEODE, ModItems.LEGENDARY_GEODE, ModItems.OPENED_COMMON_GEODE, ModItems.OPENED_RARE_GEODE, ModItems.OPENED_EPIC_GEODE, ModItems.OPENED_LEGENDARY_GEODE,

            ModBlocks.AMETHYST_PORTAL_BLOCK, ModBlocks.TITANE_PORTAL_BLOCK, ModBlocks.PALADIUM_PORTAL_BLOCK, ModBlocks.ENDIUM_PORTAL_BLOCK,
            ModBlocks.ENDIUM_PORTAL_ANGLE, ModBlocks.ENDIUM_PORTAL_HEART, ModItems.PORTAL_KEY, ModBlocks.HOME_FINDER, ModItems.HOUSING_STONE,
            ModItems.MONEY_STONE, ModItems.CORRUPTED_ZOMBIE_SPAWN_EGG, ModItems.CORRUPTED_SKELETON_SPAWN_EGG, ModItems.CORRUPTED_SLIME_SPAWN_EGG,
            // Pets
            ModItems.SNAIL_SHELL, ModItems.AMETHYST_SNAIL_SHELL, ModItems.TITANE_SNAIL_SHELL, ModItems.PALADIUM_SNAIL_SHELL, ModItems.CRAB_EGG,
            ModItems.SMALL_PET_XP, ModItems.BIG_PET_XP,
            // Mounts
            ModItems.CAPTURE_SWORD, ModItems.CAPTURE_STONE, ModItems.MOUNT_GEMSTONE, ModBlocks.BARN_MANAGER, ModBlocks.BARN_FENCE, ModBlocks.BARN_FOUNDATION, ModBlocks.BARN_INCUBATOR,
            ModItems.BANDAGE, ModItems.TUSK, ModItems.AMETHYST_HORN, ModItems.TITANE_HORN, ModItems.PALADIUM_HORN, ModItems.ELEPHANT_EGG,
            // Discs
            ModItems.FUZEIII_DISC, ModItems.FUZE_REINE_DES_NEIGES_DISC, ModItems.KUMIZ_DISC, ModItems.NATIONS_GLORY_DISC, ModItems.ROULETTE_PALADIUM_DISC,
            ModItems.REFUZAY_DISC, ModItems.PALADIUM_GO_DISC, ModItems.PALADIUM_BEST_SONG_DISC, ModItems.MII_CHALLENGE_DISC, ModItems.HALLOWEEN_DISC,
            ModItems.CHRISTMAS_DISC);

    /** What attacks and defends a base. */
    private static final List<RegistryObject<? extends ItemLike>> PILLAGE = List.of(
            // Obsidians
            ModBlocks.BIG_OBSIDIAN, ModBlocks.REDSTONE_OBSIDIAN, ModBlocks.POISONOUS_OBSIDIAN, ModBlocks.LAVA_OBSIDIAN, ModBlocks.BOOM_OBSIDIAN,
            ModBlocks.MEGA_BOOM_OBSIDIAN, ModBlocks.SLIME_OBSIDIAN, ModBlocks.SULFURIC_WATER_OBSIDIAN, ModBlocks.WITHER_OBSIDIAN, ModBlocks.WOODEN_SPIKE_OBSIDIAN,
            ModBlocks.IRON_SPIKE_OBSIDIAN, ModBlocks.GOLDEN_SPIKE_OBSIDIAN, ModBlocks.DIAMOND_SPIKE_OBSIDIAN, ModBlocks.AMETHYST_SPIKE_OBSIDIAN,
            ModBlocks.TITANE_SPIKE_OBSIDIAN, ModBlocks.PALADIUM_SPIKE_OBSIDIAN,
            // Traps
            ModBlocks.WOODEN_SPIKE, ModBlocks.IRON_SPIKE, ModBlocks.GOLDEN_SPIKE, ModBlocks.DIAMOND_SPIKE, ModBlocks.AMETHYST_SPIKE, ModBlocks.TITANE_SPIKE,
            ModBlocks.PALADIUM_SPIKE, ModBlocks.SLIMEPAD, ModBlocks.DRAWBRIDGE,
            // Guardian golem
            ModItems.GUARDIAN_STONE, ModBlocks.GUARDIAN_BLOCK, ModBlocks.GUARDIAN_KEEPER, ModItems.GUARDIAN_WHITELIST, ModItems.GUARDIAN_RENAMER, ModItems.GUARDIAN_HAMMER, ModItems.WRENCH,
            ModItems.MINI_GOLEM, ModBlocks.GUARDIAN_BOX_FRAME, ModBlocks.GUARDIAN_BOX_BLOCK, ModBlocks.FOOD_MACHINE, ModItems.GOLEM_FOOD,
            ModItems.GOLEM_SKIN_DIRTY, ModItems.GOLEM_SKIN_FUTURIST, ModItems.GOLEM_SKIN_STEAMPUNK, ModItems.GOLEM_SKIN_CHRISTMAS, ModItems.GOLEM_PARTICLES_ENDER, ModItems.GOLEM_PARTICLES_FLAME, ModItems.GOLEM_HAT_FARMER, ModItems.GOLEM_HAT_LEPRECHAUN,
            ModItems.INFERNAL_KNOCKER,
            // Explosives
            ModBlocks.BIG_TNT, ModBlocks.SPONGE_TNT, ModBlocks.WITHER_TNT, ModBlocks.ENDIUM_TNT, ModItems.DYNAMITE, ModItems.BIG_DYNAMITE,
            ModItems.NINJA_DYNAMITE, ModItems.ENDIUM_DYNAMITE,
            // Withers
            ModItems.WITHER_SKULL_FRAGMENT, ModBlocks.COMPRESSED_QUARTZ, ModBlocks.EMPOWERED_QUARTZ, ModBlocks.WITHER_RECEPTACLE, ModItems.WITHER_GEM, ModItems.PASSIVE_WITHER_GEM, ModItems.THIRSTY_WITHER_GEM, ModItems.PREDATOR_WITHER_GEM,
            ModItems.SUPREME_WITHER_GEM, ModItems.RESISTANCE_WITHER_UPGRADE, ModItems.FURTIVE_WITHER_UPGRADE, ModItems.SLIMY_WITHER_UPGRADE,
            // Arrows, finders and radios
            ModItems.FROST_ARROW, ModItems.POISON_ARROW, ModItems.SWITCH_ARROW, ModItems.SLOWNESS_ARROW, ModItems.WITHER_ARROW, ModItems.POTION_LAUNCHER,
            ModItems.GREEN_UNCLAIM_FINDER, ModItems.ORANGE_UNCLAIM_FINDER, ModItems.RED_UNCLAIM_FINDER, ModItems.BLUE_UNCLAIM_FINDER, ModItems.MODERATOR_STICK);

    /** Woods, plants and what the alchemist does with them. */
    private static final List<RegistryObject<? extends ItemLike>> PLANTS = List.of(
            // Woods
            ModBlocks.MAPLE.log(), ModBlocks.MAPLE.wood(), ModBlocks.MAPLE.strippedLog(), ModBlocks.MAPLE.strippedWood(), ModBlocks.MAPLE.shinyLog(),
            ModBlocks.MAPLE.shinyWood(), ModBlocks.MAPLE.planks(), ModBlocks.MAPLE.stairs(), ModBlocks.MAPLE.slab(), ModBlocks.MAPLE.fence(),
            ModBlocks.MAPLE.fenceGate(), ModBlocks.MAPLE.pressurePlate(), ModBlocks.MAPLE.button(), ModBlocks.MAPLE.leaves(), ModBlocks.JACARANDA.log(),
            ModBlocks.JACARANDA.wood(), ModBlocks.JACARANDA.strippedLog(), ModBlocks.JACARANDA.strippedWood(), ModBlocks.JACARANDA.shinyLog(),
            ModBlocks.JACARANDA.shinyWood(), ModBlocks.JACARANDA.planks(), ModBlocks.JACARANDA.stairs(), ModBlocks.JACARANDA.slab(), ModBlocks.JACARANDA.fence(),
            ModBlocks.JACARANDA.fenceGate(), ModBlocks.JACARANDA.pressurePlate(), ModBlocks.JACARANDA.button(), ModBlocks.JACARANDA.leaves(),
            ModBlocks.JUDEECERCIS.log(), ModBlocks.JUDEECERCIS.wood(), ModBlocks.JUDEECERCIS.strippedLog(), ModBlocks.JUDEECERCIS.strippedWood(),
            ModBlocks.JUDEECERCIS.shinyLog(), ModBlocks.JUDEECERCIS.shinyWood(), ModBlocks.JUDEECERCIS.planks(), ModBlocks.JUDEECERCIS.stairs(),
            ModBlocks.JUDEECERCIS.slab(), ModBlocks.JUDEECERCIS.fence(), ModBlocks.JUDEECERCIS.fenceGate(), ModBlocks.JUDEECERCIS.pressurePlate(),
            ModBlocks.JUDEECERCIS.button(), ModBlocks.JUDEECERCIS.leaves(), ModBlocks.OSTRYA.log(), ModBlocks.OSTRYA.wood(), ModBlocks.OSTRYA.strippedLog(),
            ModBlocks.OSTRYA.strippedWood(), ModBlocks.OSTRYA.shinyLog(), ModBlocks.OSTRYA.shinyWood(), ModBlocks.OSTRYA.planks(), ModBlocks.OSTRYA.stairs(),
            ModBlocks.OSTRYA.slab(), ModBlocks.OSTRYA.fence(), ModBlocks.OSTRYA.fenceGate(), ModBlocks.OSTRYA.pressurePlate(), ModBlocks.OSTRYA.button(),
            ModBlocks.OSTRYA.leaves(), ModBlocks.WATER_BIRCH.log(), ModBlocks.WATER_BIRCH.wood(), ModBlocks.WATER_BIRCH.strippedLog(),
            ModBlocks.WATER_BIRCH.strippedWood(), ModBlocks.WATER_BIRCH.planks(), ModBlocks.WATER_BIRCH.stairs(), ModBlocks.WATER_BIRCH.slab(),
            ModBlocks.WATER_BIRCH.fence(), ModBlocks.WATER_BIRCH.fenceGate(), ModBlocks.WATER_BIRCH.pressurePlate(), ModBlocks.WATER_BIRCH.button(),
            ModBlocks.WATER_BIRCH.leaves(), ModBlocks.DEAD.log(), ModBlocks.DEAD.wood(), ModBlocks.DEAD.strippedLog(), ModBlocks.DEAD.strippedWood(),
            ModBlocks.DEAD.planks(), ModBlocks.DEAD.stairs(), ModBlocks.DEAD.slab(), ModBlocks.DEAD.fence(), ModBlocks.DEAD.fenceGate(),
            ModBlocks.DEAD.pressurePlate(), ModBlocks.DEAD.button(),
            // Saplings and crops
            ModBlocks.MAPLE_SAPLING, ModBlocks.JACARANDA_SAPLING, ModBlocks.JUDEECERCIS_SAPLING, ModBlocks.OSTRYA_SAPLING, ModBlocks.WATER_BIRCH_SAPLING,
            ModBlocks.XP_BUSH, ModBlocks.FERTILE_SOIL, ModItems.EGGPLANT, ModItems.CHERVIL, ModItems.KIWANO, ModItems.ORANGEBLUE, ModItems.EGGPLANT_SEEDS,
            ModItems.CHERVIL_SEEDS, ModItems.KIWANO_SEEDS, ModItems.ORANGEBLUE_SEEDS,
            // Flowers
            ModBlocks.CLOVER, ModBlocks.ABSINTHE, ModBlocks.MINT_FLOWER, ModBlocks.ORTIE, ModBlocks.ACTAEAPACHYPODA, ModBlocks.CLATHRUSARCHERI, ModBlocks.SAUGE,
            ModBlocks.HARPAGOPHYTUM, ModBlocks.MINERAL_FLOWER, ModBlocks.PALADIUM_FLOWER, ModBlocks.ENDIUM_FLOWER, ModItems.AMETHYST_POLLEN,
            ModItems.TITANE_POLLEN, ModItems.PALADIUM_POLLEN, ModItems.ENDIUM_POLLEN,
            // Alchemy
            ModBlocks.CAULDRON_CORE, ModBlocks.CAULDRON_CASING, ModItems.EXTRACTOR, ModItems.FLASK_BOTTLE, ModItems.GLUEBALL_PATTERN, ModItems.GREEN_GLUEBALL,
            ModItems.BLUE_GLUEBALL, ModItems.YELLOW_GLUEBALL, ModItems.RED_GLUEBALL, ModItems.ORANGE_GLUEBALL, ModItems.GRAY_GLUEBALL, ModItems.PURPLE_GLUEBALL,
            ModItems.GREEN_FLASH_GLUEBALL, ModItems.GREEN_DARK_GLUEBALL, ModItems.CYAN_GLUEBALL, ModItems.SULFURIC_WATER_BUCKET, ModItems.ANGELIC_WATER_BUCKET, ModItems.IMPERFECT_PURIFITE,
            ModItems.MEDIUM_PURIFITE, ModItems.AWESOME_PURIFITE, ModItems.PERFECT_PURIFITE);

    /** The lucky blocks, then what only they give. */
    private static final List<RegistryObject<? extends ItemLike>> LUCKY = List.of(
            // Blocks
            ModBlocks.PALADIUM_LUCKY_BLOCK, ModBlocks.FINDIUM_LUCKY_BLOCK, ModBlocks.ENDIUM_LUCKY_BLOCK, ModBlocks.BLACK_LUCKY_BLOCK,
            ModBlocks.LEGACY_PALADIUM_LUCKY_BLOCK, ModBlocks.FAKE_PALADIUM_BLOCK, ModBlocks.FAKE_GREEN_PALADIUM_BLOCK, ModBlocks.MARCH_LUCKY_BLOCK, ModBlocks.EASTER_LUCKY_BLOCK, ModBlocks.MAY_LUCKY_BLOCK,
            ModBlocks.JUNE_LUCKY_BLOCK, ModBlocks.JULY_LUCKY_BLOCK, ModBlocks.AUGUST_LUCKY_BLOCK, ModBlocks.SEPTEMBER_LUCKY_BLOCK,
            ModBlocks.HALLOWEEN_LUCKY_BLOCK, ModBlocks.NOVEMBER_LUCKY_BLOCK, ModBlocks.CHRISTMAS_LUCKY_BLOCK, ModBlocks.LUCKY_DRAWER,
            ModBlocks.CORRUPTED_LUCKY_DRAWER, ModItems.MARCH_TICKET, ModItems.EASTER_TICKET, ModItems.MAY_TICKET, ModItems.JUNE_TICKET, ModItems.JULY_TICKET,
            ModItems.AUGUST_TICKET, ModItems.SEPTEMBER_TICKET, ModItems.CORRUPTED_TICKET,
            // Items
            ModBlocks.HUNTER_FLOWER, ModBlocks.LUCKY_FLOWER, ModBlocks.KAWAII_TNT, ModBlocks.LESS_KAWAII_TNT, ModBlocks.SAFE, ModBlocks.MEGASAFE,
            ModBlocks.ULTRASAFE, ModItems.CORRUPTED_LEGENDARY_STONE, ModItems.HALLOWEEN_STONE, ModItems.SHATTERED_HALLOWEEN_STONE, ModItems.CHRISTMAS_STONE,
            ModItems.PET_SNACK, ModItems.FUNNY_WITHER_GEM, ModItems.BLUE_CANDY, ModItems.GREEN_CANDY, ModItems.PURPLE_CANDY,
            ModItems.YELLOW_CANDY, ModItems.RAINBOW_CANDY, ModItems.MEDIUM_PET_XP, ModItems.GIFT, ModItems.RADIO, ModItems.PARALYZING_RADIO, ModItems.ADMIN_RADIO,
            ModItems.SPEED_APPLE, ModItems.CANDY, ModItems.BLAZE_AND_STEEL, ModItems.GALETTE, ModItems.POCKET_ENDER_CHEST, ModItems.VOLLEY_BALL,
            ModItems.BIONIC_SNOWBALL, ModItems.CHUNK_ANALYSER, ModItems.DOLPHIN_NOISE_BOX, ModItems.DOUBLE_ICE_CREAM, ModItems.DRUM, ModItems.LASSO,
            ModItems.PLAYER_SADDLE, ModItems.CHRISTMAS_HELMET, ModItems.CHRISTMAS_CHESTPLATE, ModItems.CHRISTMAS_LEGGINGS, ModItems.CHRISTMAS_BOOTS,
            ModItems.CAVE_HELMET, ModItems.JETPACK, ModItems.WEIGHTED_BOOTS, ModItems.LUCKY_SWORD, ModItems.ENDIUM_GAUNTLET, ModItems.GRAPPLE,
            ModItems.SPIDER_GLOVE, ModItems.SPACE_BURGER, ModItems.LUCKY_BEANS, ModItems.DIVINE_PURIFITE, ModItems.CORRUPTED_POWDER,
            ModItems.CORRUPTED_CHRONOMETER, ModItems.CORRUPTED_PARASITE, ModItems.CORRUPTED_STEEL_PLATE, ModItems.CORRUPTED_SKULL, ModItems.CORRUPTED_SWORD,
            ModItems.CORRUPTED_FREEZE_POTION, ModItems.CORRUPTED_POTION, ModItems.MAGIC_POTION, ModItems.JOB_QUEST_POTION, ModItems.X10_XP_POTION);

    public static final RegistryObject<CreativeModeTab> RE_PALAMOD = tab("re_palamod", null, () -> new ItemStack(ModBlocks.PALADIUM_SET.block().get()), output -> {
        PALADIUM.forEach(entry -> output.accept(entry.get()));
        ModItems.GUARDIAN_GEAR.values().forEach(entry -> output.accept(entry.get()));
    });
    public static final RegistryObject<CreativeModeTab> PILLAGE_TAB = tab("pillage", "re_palamod", () -> new ItemStack(ModItems.BIG_DYNAMITE.get()), output -> PILLAGE.forEach(entry -> output.accept(entry.get())));
    public static final RegistryObject<CreativeModeTab> PLANTS_TAB = tab("plants", "pillage", () -> new ItemStack(ModBlocks.JACARANDA_SAPLING.get()), output -> {
        PLANTS.forEach(entry -> output.accept(entry.get()));
        ModBlocks.JOINERY.forEach(wood -> Stream.of(wood.door(), wood.trapdoor(), wood.sign(), wood.hangingSign(), wood.boat(), wood.chestBoat()).forEach(entry -> output.accept(entry.get())));
    });
    public static final RegistryObject<CreativeModeTab> LUCKY_TAB = tab("lucky_block", "plants", () -> new ItemStack(ModBlocks.PALADIUM_LUCKY_BLOCK.get()), output -> LUCKY.forEach(entry -> output.accept(entry.get())));
    public static final RegistryObject<CreativeModeTab> PROPSY = tab("decoration", "lucky_block", () -> new ItemStack(DecorBlocks.get("chiseled_gold_masonry")), output -> DecorBlocks.all().values().forEach(block -> output.accept(block.get())));

    private static RegistryObject<CreativeModeTab> tab(String id, @Nullable String before, Supplier<ItemStack> icon, Consumer<Consumer<ItemLike>> content) {
        return TABS.register(id, () -> {
            CreativeModeTab.Builder tab = CreativeModeTab.builder().title(Component.translatable("item_group.repalamod." + id)).icon(icon)
                    .displayItems((parameters, output) -> content.accept(item -> {
                        if (BedrockContent.allows(Profiles.current(), item)) output.accept(item);
                    }));
            return (before == null ? tab : tab.withTabsBefore(RepalamodMod.id(before))).build();
        });
    }

    /** Fills the tabs again after a change of the settings: the game only does it when it enters a world. */
    public static void rebuild(FeatureFlagSet features, boolean operator, HolderLookup.Provider registries) {
        CreativeModeTab.ItemDisplayParameters parameters = new CreativeModeTab.ItemDisplayParameters(features, operator, registries);
        TABS.getEntries().forEach(tab -> tab.get().buildContents(parameters));
        CreativeModeTabs.searchTab().buildContents(parameters);
    }

    private ModTabs() {}

    @SubscribeEvent
    public static void addOperatorItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.OP_BLOCKS && event.hasPermissions()) event.accept(ModItems.ADMIN_RADIO);
    }
}
