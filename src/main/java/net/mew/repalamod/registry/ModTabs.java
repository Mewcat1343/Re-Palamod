package net.mew.repalamod.registry;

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

    /** What the creative tab shows, in this order. */
    private static final List<RegistryObject<? extends ItemLike>> CONTENT = List.of(
            // Trees
            ModBlocks.MAPLE.shinyLog(), ModBlocks.MAPLE.shinyWood(), ModBlocks.JUDEECERCIS.shinyLog(), ModBlocks.JUDEECERCIS.shinyWood(),
            ModBlocks.JUDEECERCIS.strippedLog(), ModBlocks.JUDEECERCIS.strippedWood(), ModBlocks.JUDEECERCIS.fenceGate(),
            ModBlocks.JUDEECERCIS.button(), ModBlocks.JUDEECERCIS.pressurePlate(), ModBlocks.JACARANDA.shinyLog(),
            ModBlocks.JACARANDA.shinyWood(), ModBlocks.JACARANDA.strippedLog(), ModBlocks.JACARANDA.strippedWood(),
            ModBlocks.OSTRYA.shinyLog(), ModBlocks.OSTRYA.shinyWood(), ModBlocks.OSTRYA.strippedLog(), ModBlocks.OSTRYA.strippedWood(),
            ModBlocks.OSTRYA.stairs(), ModBlocks.OSTRYA.slab(), ModBlocks.OSTRYA.fence(), ModBlocks.OSTRYA.fenceGate(),
            ModBlocks.OSTRYA.button(), ModBlocks.OSTRYA.pressurePlate(), ModBlocks.OSTRYA_SAPLING, ModBlocks.MAPLE_SAPLING, ModBlocks.JACARANDA_SAPLING,
            ModBlocks.JUDEECERCIS_SAPLING, ModBlocks.WATER_BIRCH_SAPLING, ModBlocks.XP_BUSH, ModBlocks.CLOVER, ModBlocks.VAULT, ModBlocks.WATER_BIRCH.log(),
            ModBlocks.WATER_BIRCH.wood(), ModBlocks.WATER_BIRCH.strippedLog(), ModBlocks.WATER_BIRCH.strippedWood(),
            ModBlocks.WATER_BIRCH.planks(), ModBlocks.WATER_BIRCH.leaves(), ModBlocks.WATER_BIRCH.stairs(), ModBlocks.WATER_BIRCH.slab(),
            ModBlocks.WATER_BIRCH.fence(), ModBlocks.WATER_BIRCH.fenceGate(), ModBlocks.WATER_BIRCH.button(),
            ModBlocks.WATER_BIRCH.pressurePlate(), ModBlocks.ABSINTHE, ModBlocks.MINT_FLOWER, ModBlocks.ORTIE, ModBlocks.ACTAEAPACHYPODA,
            ModBlocks.HUNTER_FLOWER, ModBlocks.MINERAL_FLOWER, ModBlocks.CLATHRUSARCHERI, ModBlocks.SAUGE, ModBlocks.HARPAGOPHYTUM,
            ModBlocks.LUCKY_FLOWER, ModBlocks.PALADIUM_FLOWER, ModBlocks.ENDIUM_FLOWER,
            // Blocks, ores and decoration
            ModBlocks.AMETHYST_SET.block(), ModBlocks.AMETHYST_SET.stairs(), ModBlocks.AMETHYST_SET.slab(), ModBlocks.TITANE_SET.block(),
            ModBlocks.TITANE_SET.stairs(), ModBlocks.TITANE_SET.slab(), ModBlocks.PALADIUM_SET.block(), ModBlocks.PALADIUM_SET.stairs(),
            ModBlocks.PALADIUM_SET.slab(), ModBlocks.TRIXIUM_BLOCK, ModBlocks.FINDIUM_SET.block(), ModBlocks.FINDIUM_SET.stairs(),
            ModBlocks.FINDIUM_SET.slab(), ModBlocks.GREEN_PALADIUM_SET.block(), ModBlocks.GREEN_PALADIUM_SET.stairs(),
            ModBlocks.GREEN_PALADIUM_SET.slab(), ModBlocks.ENDIUM_SET.block(), ModBlocks.ENDIUM_SET.stairs(), ModBlocks.ENDIUM_SET.slab(),
            ModBlocks.CAVEBLOCK, ModBlocks.ENDIUM_CAVE_BLOCK, ModBlocks.GRINDER_FRAME_BLOCK, ModBlocks.GRINDER_CASING_BLOCK,
            ModBlocks.GRINDER_BLOCK, ModBlocks.PALADIUM_FURNACE, ModBlocks.MYSTICAL_BOOKSHELF, ModBlocks.CORRUPTED_BLOCK,
            ModBlocks.CORRUPTED_ORE, ModBlocks.BIG_OBSIDIAN, ModBlocks.POISONOUS_OBSIDIAN, ModBlocks.LAVA_OBSIDIAN,
            ModBlocks.BOOM_OBSIDIAN, ModBlocks.MEGA_BOOM_OBSIDIAN, ModBlocks.WOODEN_SPIKE_OBSIDIAN, ModBlocks.SLIME_OBSIDIAN,
            ModBlocks.IRON_SPIKE_OBSIDIAN, ModBlocks.GOLDEN_SPIKE_OBSIDIAN, ModBlocks.DIAMOND_SPIKE_OBSIDIAN,
            ModBlocks.AMETHYST_SPIKE_OBSIDIAN, ModBlocks.TITANE_SPIKE_OBSIDIAN, ModBlocks.PALADIUM_SPIKE_OBSIDIAN,
            ModBlocks.SULFURIC_WATER_OBSIDIAN, ModBlocks.WITHER_OBSIDIAN, ModBlocks.LUCKY_DRAWER, ModBlocks.PALADIUM_LUCKY_BLOCK,
            ModBlocks.CORRUPTED_LUCKY_DRAWER, ModBlocks.ENDIUM_TNT, ModBlocks.KAWAII_TNT, ModBlocks.LESS_KAWAII_TNT, ModBlocks.BIG_TNT,
            ModBlocks.SPONGE_TNT, ModBlocks.WITHER_TNT, ModBlocks.DRAWBRIDGE, ModBlocks.GOLDEN_TANK, ModBlocks.DIAMOND_TANK,
            ModBlocks.AMETHYST_TANK, ModBlocks.TITANE_TANK, ModBlocks.PALADIUM_TANK, ModBlocks.EMERALD_TANK,
            ModBlocks.GREEN_PALADIUM_TANK, ModBlocks.ENDIUM_TANK, ModBlocks.GUARDIAN_BOX_FRAME, ModBlocks.GUARDIAN_BOX_BLOCK,
            ModBlocks.FINDIUM_LUCKY_BLOCK, ModBlocks.BLACK_LUCKY_BLOCK, ModBlocks.ENDIUM_LUCKY_BLOCK,
            ModBlocks.LEGACY_PALADIUM_LUCKY_BLOCK, ModBlocks.MARCH_LUCKY_BLOCK, ModBlocks.EASTER_LUCKY_BLOCK, ModBlocks.MAY_LUCKY_BLOCK, ModBlocks.JUNE_LUCKY_BLOCK, ModBlocks.JULY_LUCKY_BLOCK,
            ModBlocks.AUGUST_LUCKY_BLOCK, ModBlocks.SEPTEMBER_LUCKY_BLOCK, ModBlocks.HALLOWEEN_LUCKY_BLOCK, ModBlocks.NOVEMBER_LUCKY_BLOCK, ModBlocks.CHRISTMAS_LUCKY_BLOCK,
            ModBlocks.COBBLEBREAKER, ModBlocks.PALAMACHINE, ModBlocks.CRUSHER, ModBlocks.AMETHYST_CHEST, ModBlocks.TITANE_CHEST,
            ModBlocks.PALADIUM_CHEST, ModBlocks.GREEN_PALADIUM_CHEST, ModBlocks.ENDIUM_CHEST, ModBlocks.AMETHYST_ANVIL, ModBlocks.TITANE_ANVIL, ModBlocks.PALADIUM_ANVIL, ModBlocks.OUTPOST_TOTEM, ModBlocks.CAULDRON_CORE, ModBlocks.CAULDRON_CASING, ModBlocks.MINING_GATE, ModBlocks.CORRUPTED_GATE, ModBlocks.CORRUPTED_SOIL, ModBlocks.CORRUPTED_STONE, ModBlocks.ELEVATOR, ModBlocks.FERTILE_SOIL, ModBlocks.HOME_FINDER, ModItems.AMETHYST_DRAWER_UPGRADE,
            ModItems.TITANE_DRAWER_UPGRADE, ModItems.PALADIUM_DRAWER_UPGRADE, ModItems.GREEN_PALADIUM_DRAWER_UPGRADE, ModItems.ENDIUM_DRAWER_UPGRADE, ModBlocks.SAFE, ModBlocks.MEGASAFE, ModBlocks.ULTRASAFE,
            ModBlocks.EXPEDITION_GATE, ModBlocks.PALADIUM_HOPPER, ModBlocks.AMETHYST_PORTAL_BLOCK, ModBlocks.TITANE_PORTAL_BLOCK, ModBlocks.PALADIUM_PORTAL_BLOCK, ModBlocks.ENDIUM_PORTAL_BLOCK,
            ModBlocks.ENDIUM_PORTAL_ANGLE, ModBlocks.ENDIUM_PORTAL_HEART, ModItems.PORTAL_KEY, ModItems.AMETHYST_COMPASS, ModItems.TITANE_COMPASS, ModItems.PALADIUM_COMPASS, ModItems.ENDIUM_COMPASS, ModBlocks.REDSTONE_OBSIDIAN, ModBlocks.UNSTABLE_ORE, ModBlocks.DEEPSLATE_FINDIUM_ORE,
            ModBlocks.WOODEN_SPIKE, ModBlocks.IRON_SPIKE, ModBlocks.GOLDEN_SPIKE, ModBlocks.DIAMOND_SPIKE, ModBlocks.AMETHYST_SPIKE,
            ModBlocks.TITANE_SPIKE, ModBlocks.PALADIUM_SPIKE, ModBlocks.SLIMEPAD,
            ModBlocks.XP_ORE, ModBlocks.DEEPSLATE_XP_ORE, ModBlocks.BROKEN_SPAWNER, ModBlocks.AMETHYST_SPAWNER, ModBlocks.TITANE_SPAWNER,
            ModBlocks.PALADIUM_SPAWNER, ModBlocks.ENDIUM_SPAWNER,
            // More trees
            ModBlocks.DEAD.log(), ModBlocks.DEAD.wood(), ModBlocks.DEAD.strippedLog(), ModBlocks.DEAD.strippedWood(),
            ModBlocks.AMETHYST_ORE, ModBlocks.DEEPSLATE_AMETHYST_ORE, ModBlocks.TITANE_ORE, ModBlocks.DEEPSLATE_TITANE_ORE,
            ModBlocks.PALADIUM_ORE, ModBlocks.DEEPSLATE_PALADIUM_ORE, ModBlocks.FINDIUM_ORE, ModBlocks.TRIXIUM_ORE, ModBlocks.INVOKER_ORE,
            ModBlocks.GREEN_PALADIUM_ORE, ModBlocks.DEEPSLATE_GREEN_PALADIUM_ORE, ModBlocks.ENDIUM_FRAGMENT_ORE,
            ModBlocks.DEEPSLATE_ENDIUM_FRAGMENT_ORE, ModBlocks.DEAD.planks(), ModBlocks.MAPLE.log(), ModBlocks.MAPLE.wood(),
            ModBlocks.MAPLE.planks(), ModBlocks.JACARANDA.log(), ModBlocks.JACARANDA.wood(), ModBlocks.JACARANDA.planks(),
            ModBlocks.JUDEECERCIS.log(), ModBlocks.JUDEECERCIS.wood(), ModBlocks.JUDEECERCIS.planks(), ModBlocks.OSTRYA.log(),
            ModBlocks.OSTRYA.wood(), ModBlocks.OSTRYA.planks(), ModBlocks.JACARANDA.leaves(), ModBlocks.MAPLE.leaves(),
            ModBlocks.JUDEECERCIS.leaves(), ModBlocks.OSTRYA.leaves(), ModBlocks.MAPLE.strippedLog(), ModBlocks.MAPLE.strippedWood(),
            ModBlocks.MAPLE.slab(), ModBlocks.MAPLE.stairs(), ModBlocks.MAPLE.button(), ModBlocks.MAPLE.pressurePlate(),
            ModBlocks.MAPLE.fence(), ModBlocks.MAPLE.fenceGate(), ModBlocks.DEAD.stairs(), ModBlocks.DEAD.slab(), ModBlocks.DEAD.fence(),
            ModBlocks.DEAD.fenceGate(), ModBlocks.DEAD.pressurePlate(), ModBlocks.DEAD.button(), ModBlocks.JACARANDA.stairs(),
            ModBlocks.JACARANDA.slab(), ModBlocks.JACARANDA.fence(), ModBlocks.JACARANDA.fenceGate(), ModBlocks.JACARANDA.pressurePlate(),
            ModBlocks.JACARANDA.button(), ModBlocks.JUDEECERCIS.stairs(), ModBlocks.JUDEECERCIS.slab(), ModBlocks.JUDEECERCIS.fence(),
            ModBlocks.PAVE,
            // Miscellaneous items
            ModItems.TUSK, ModItems.XP_BERRY, ModItems.AMETHYST_INGOT, ModItems.TITANE_INGOT, ModItems.PALADIUM_INGOT, ModItems.FINDIUM,
            ModItems.TRIXIUM, ModItems.GREEN_PALADIUM_INGOT, ModItems.INVOKER_STONE, ModItems.ENDIUM_FRAGMENT, ModItems.ENDIUM_NUGGET,
            ModItems.ENDIUM_INGOT, ModItems.COMPRESSED_AMETHYST, ModItems.COMPRESSED_TITANE, ModItems.COMPRESSED_PALADIUM,
            ModItems.COMPRESSED_GREEN_PALADIUM, ModItems.COMPRESSED_ENDIUM, ModItems.PALADIUM_HEART, ModItems.ENDIUM_HEART,
            ModItems.AMETHYST_POLLEN, ModItems.TITANE_POLLEN, ModItems.PALADIUM_POLLEN, ModItems.ENDIUM_POLLEN, ModItems.IRON_PARTICLES,
            ModItems.COPPER_PARTICLES, ModItems.GOLD_PARTICLES, ModItems.EMERALD_PARTICLES, ModItems.DIAMOND_PARTICLES, ModItems.AMETHYST_PARTICLES,
            ModItems.TITANE_PARTICLES, ModItems.PALADIUM_PARTICLES, ModItems.EGGPLANT, ModItems.CHERVIL, ModItems.KIWANO, ModItems.ORANGEBLUE,
            ModItems.EGGPLANT_SEEDS, ModItems.CHERVIL_SEEDS, ModItems.KIWANO_SEEDS, ModItems.ORANGEBLUE_SEEDS,
            ModItems.GOLD_MIXED_COAL, ModItems.AMETHYST_COAL, ModItems.TITANE_COAL, ModItems.PALADIUM_COAL, ModItems.COPPER_STICK,
            ModItems.GOLDEN_STICK, ModItems.IRON_STICK, ModItems.AMETHYST_STICK, ModItems.TITANE_STICK, ModItems.PALADIUM_STICK,
            ModItems.GREEN_PALADIUM_STICK, ModItems.ENDIUM_STICK, ModItems.SOCKET, ModItems.BLOCK_PATTERN, ModItems.INGOT_PATTERN,
            ModItems.SWORD_PATTERN, ModItems.BROADSWORD_PATTERN, ModItems.FASTSWORD_PATTERN, ModItems.PICKAXE_PATTERN,
            ModItems.AXE_PATTERN, ModItems.SHOVEL_PATTERN, ModItems.RADIUS_HOE_PATTERN, ModItems.HAMMER_PATTERN,
            ModItems.EXCAVATOR_PATTERN, ModItems.DIAMOND_STRING, ModItems.LEATHER_BACKPACK, ModItems.AMETHYST_BACKPACK,
            ModItems.TITANE_BACKPACK, ModItems.PALADIUM_BACKPACK, ModItems.GREEN_PALADIUM_BACKPACK, ModItems.ENDIUM_BACKPACK,
            ModItems.SNAIL_SHELL, ModItems.AMETHYST_SNAIL_SHELL, ModItems.TITANE_SNAIL_SHELL, ModItems.PALADIUM_SNAIL_SHELL,
            ModItems.HANG_GLIDER, ModItems.WING, ModItems.DISCRETION_AMULET, ModItems.VOYANCE_AMULET, ModItems.COMBAT_AMULET,
            ModItems.MAGMA_AMULET, ModItems.HUNTER_AMULET, ModItems.FROST_ARROW, ModItems.POISON_ARROW, ModItems.SWITCH_ARROW,
            ModItems.SLOWNESS_ARROW, ModItems.WITHER_ARROW, ModItems.MONEY_STONE, ModItems.IRON_SPEAR, ModItems.ENDIUM_SPEAR, ModItems.COMMON_RUNE_FRAGMENT, ModItems.RARE_RUNE_FRAGMENT,
            ModItems.COMMON_RUNE, ModItems.RARE_RUNE, ModItems.EPIC_RUNE, ModItems.LEGENDARY_RUNE, ModItems.PARCHMENT, ModItems.KEYRING,
            ModItems.FUZEIII_DISC,
            ModItems.FUZE_REINE_DES_NEIGES_DISC, ModItems.KUMIZ_DISC, ModItems.NATIONS_GLORY_DISC, ModItems.ROULETTE_PALADIUM_DISC,
            ModItems.REFUZAY_DISC, ModItems.PALADIUM_GO_DISC, ModItems.PALADIUM_BEST_SONG_DISC, ModItems.MII_CHALLENGE_DISC,
            ModItems.HALLOWEEN_DISC, ModItems.CHRISTMAS_DISC, ModItems.DYNAMITE, ModItems.BIG_DYNAMITE, ModItems.NINJA_DYNAMITE,
            ModItems.ENDIUM_DYNAMITE, ModItems.LEGENDARY_STONE_OF_CHAOS, ModItems.LEGENDARY_STONE_OF_FORTUNE,
            ModItems.LEGENDARY_STONE_OF_TELEPORTATION, ModItems.LEGENDARY_STONE_OF_JOBS, ModItems.LEGENDARY_STONE_OF_POWER,
            ModItems.LEGENDARY_STONE_OF_INVISIBILITY, ModItems.CORRUPTED_LEGENDARY_STONE, ModItems.HALLOWEEN_STONE,
            ModItems.SHATTERED_HALLOWEEN_STONE, ModItems.CHRISTMAS_STONE, ModItems.LEGENDARY_STONE_RANDOM, ModItems.SPEED_ORB,
            ModItems.JUMP_ORB, ModItems.HEAL_ORB, ModItems.STRENGTH_ORB, ModItems.KNOCKBACK_ORB, ModItems.MAGNET, ModItems.MAGICAL_TOOL,
            ModItems.POTION_LAUNCHER, ModItems.MODERATOR_STICK, ModItems.SPEED_STICK, ModItems.STRENGTH_STICK, ModItems.JUMP_STICK, ModItems.HEAL_STICK,
            ModItems.DAMAGE_STICK, ModItems.TELEPORTATION_STICK, ModItems.HYPERJUMP_STICK, ModItems.STICK_OF_THE_GODS,
            ModItems.LIGHTNING_POTION, ModItems.FLASK_BOTTLE, ModItems.SULFURIC_WATER_BUCKET, ModItems.ANGELIC_WATER_BUCKET,
            ModItems.FURNACE_UPGRADE, ModItems.PET_SNACK, ModItems.AMETHYST_DYNAMITE, ModItems.TITANE_DYNAMITE,
            ModItems.PALADIUM_DYNAMITE, ModItems.FUNNY_WITHER_GEM, ModItems.RAW_AMETHYST, ModItems.RAW_TITANE, ModItems.WITHER_GEM,
            ModItems.PASSIVE_WITHER_GEM, ModItems.THIRSTY_WITHER_GEM, ModItems.PREDATOR_WITHER_GEM, ModItems.SUPREME_WITHER_GEM,
            ModItems.RAW_PALADIUM, ModItems.RAW_GREEN_PALADIUM, ModItems.GREEN_UNCLAIM_FINDER, ModItems.ORANGE_UNCLAIM_FINDER,
            ModItems.RED_UNCLAIM_FINDER, ModItems.BLUE_UNCLAIM_FINDER, ModItems.BLUE_CANDY, ModItems.GREEN_CANDY, ModItems.PURPLE_CANDY,
            ModItems.YELLOW_CANDY, ModItems.RAINBOW_CANDY, ModItems.AMETHYST_COBBLEBREAKER_UPGRADE, ModItems.TITANE_COBBLEBREAKER_UPGRADE,
            ModItems.PALADIUM_COBBLEBREAKER_UPGRADE, ModItems.SMALL_PET_XP, ModItems.MEDIUM_PET_XP, ModItems.BIG_PET_XP,
            ModItems.MINER_XP_BOTTLE, ModItems.FARMER_XP_BOTTLE, ModItems.HUNTER_XP_BOTTLE, ModItems.ALCHEMIST_XP_BOTTLE,
            ModItems.ENDIUM_PARTICLE, ModItems.RAW_AMETHYST_NUGGET, ModItems.RAW_TITANE_NUGGET, ModItems.RAW_PALADIUM_NUGGET,
            ModItems.RAW_GREEN_PALADIUM_NUGGET, ModBlocks.DEEPSLATE_AMETHYST_NUGGET_ORE, ModBlocks.DEEPSLATE_TITANE_NUGGET_ORE,
            ModBlocks.DEEPSLATE_PALADIUM_NUGGET_ORE, ModBlocks.DEEPSLATE_GREEN_PALADIUM_NUGGET_ORE, ModBlocks.AMETHYST_NUGGET_ORE,
            ModBlocks.TITANE_NUGGET_ORE, ModBlocks.PALADIUM_NUGGET_ORE, ModBlocks.GREEN_PALADIUM_NUGGET_ORE,
            ModBlocks.DEEPSLATE_RANDOM_ORE, ModItems.GIFT, ModItems.MIXED_ENDIUM_INGOT, ModItems.AMETHYST_SWORD_HEAD, ModItems.AMETHYST_BROADSWORD_HEAD, ModItems.AMETHYST_FASTSWORD_HEAD, ModItems.AMETHYST_PICKAXE_HEAD, ModItems.AMETHYST_AXE_HEAD, ModItems.AMETHYST_SHOVEL_HEAD, ModItems.AMETHYST_HOE_HEAD, ModItems.AMETHYST_HAMMER_HEAD, ModItems.AMETHYST_EXCAVATOR_HEAD, ModItems.TITANE_SWORD_HEAD, ModItems.TITANE_BROADSWORD_HEAD, ModItems.TITANE_FASTSWORD_HEAD, ModItems.TITANE_PICKAXE_HEAD, ModItems.TITANE_AXE_HEAD, ModItems.TITANE_SHOVEL_HEAD, ModItems.TITANE_HOE_HEAD, ModItems.TITANE_HAMMER_HEAD, ModItems.TITANE_EXCAVATOR_HEAD, ModItems.PALADIUM_EXCAVATOR_HEAD, ModItems.GREEN_PALADIUM_EXCAVATOR_HEAD,
            ModItems.PALADIUM_SWORD_HEAD,
            ModItems.PALADIUM_BROADSWORD_HEAD, ModItems.PALADIUM_FASTSWORD_HEAD, ModItems.PALADIUM_PICKAXE_HEAD,
            ModItems.PALADIUM_AXE_HEAD, ModItems.PALADIUM_SHOVEL_HEAD, ModItems.PALADIUM_HOE_HEAD, ModItems.PALADIUM_HAMMER_HEAD,
            ModItems.GREEN_PALADIUM_SWORD_HEAD, ModItems.GREEN_PALADIUM_BROADSWORD_HEAD, ModItems.GREEN_PALADIUM_FASTSWORD_HEAD,
            ModItems.GREEN_PALADIUM_PICKAXE_HEAD, ModItems.GREEN_PALADIUM_AXE_HEAD, ModItems.GREEN_PALADIUM_SHOVEL_HEAD,
            ModItems.GREEN_PALADIUM_HOE_HEAD, ModItems.GREEN_PALADIUM_HAMMER_HEAD, ModItems.HOOD_HELMET, ModItems.CAPTURE_SWORD,
            ModItems.CAPTURE_STONE, ModItems.CORRUPTED_ZOMBIE_SPAWN_EGG, ModItems.CORRUPTED_SKELETON_SPAWN_EGG, ModItems.CORRUPTED_SLIME_SPAWN_EGG, ModItems.MANELIOS_KEY, ModItems.NIMBRIA_KEY, ModItems.TALIKUS_KEY, ModItems.VITALYS_KEY, ModItems.VORAGOS_KEY,
            ModItems.RADIO, ModItems.PARALYZING_RADIO, ModItems.ADMIN_RADIO, ModItems.AMETHYST_NUGGET, ModItems.TITANE_NUGGET,
            ModItems.PALADIUM_NUGGET, ModItems.GREEN_PALADIUM_NUGGET, ModItems.RAW_INVOKER_STONE, ModItems.RAW_INVOKER_STONE_NUGGET,
            ModItems.RESISTANCE_WITHER_UPGRADE, ModItems.FURTIVE_WITHER_UPGRADE, ModItems.SPEED_APPLE, ModItems.CANDY,
            ModItems.CHOCOLATE_MILK, ModItems.SLIMY_WITHER_UPGRADE, ModItems.BLAZE_AND_STEEL, ModItems.EASTER_TICKET, ModItems.GALETTE,
            ModItems.POCKET_ENDER_CHEST, ModItems.INVOKER_NUGGET, ModItems.VOLLEY_BALL, ModItems.BIONIC_SNOWBALL, ModItems.MARCH_TICKET, ModItems.MAY_TICKET, ModItems.SEPTEMBER_TICKET, ModItems.AUGUST_TICKET,
            ModItems.CHUNK_ANALYSER, ModItems.CRAB_EGG, ModItems.DOLPHIN_NOISE_BOX, ModItems.JULY_TICKET, ModItems.DOUBLE_ICE_CREAM,
            ModItems.DRUM, ModItems.INFERNAL_KNOCKER, ModItems.JUNE_TICKET, ModItems.MOON_PIECE, ModItems.LASSO, ModItems.SPAWNER_FINDER,
            ModItems.PLAYER_SADDLE,
            // Weapons, tools and armour
            ModItems.AMETHYST_ARMOR_HELMET, ModItems.AMETHYST_ARMOR_CHESTPLATE, ModItems.AMETHYST_ARMOR_LEGGINGS,
            ModItems.AMETHYST_ARMOR_BOOTS, ModItems.AMETHYST_SWORD, ModItems.AMETHYST_BROADSWORD, ModItems.AMETHYST_FASTSWORD,
            ModItems.AMETHYST_PICKAXE, ModItems.AMETHYST_AXE, ModItems.AMETHYST_SHOVEL, ModItems.AMETHYST_RADIUS_HOE,
            ModItems.AMETHYST_HAMMER, ModItems.AMETHYST_EXCAVATOR, ModItems.AMETHYST_BUILDER_WAND, ModItems.AMETHYST_SEEDPLANTER,
            ModItems.AMETHYST_BIG_RING, ModItems.AMETHYST_MEDIUM_RING, ModItems.AMETHYST_SMALL_RING, ModItems.AMETHYST_KEY,
            ModItems.TITANE_ARMOR_HELMET, ModItems.TITANE_ARMOR_CHESTPLATE, ModItems.TITANE_ARMOR_LEGGINGS, ModItems.TITANE_ARMOR_BOOTS,
            ModItems.TITANE_SWORD, ModItems.TITANE_BROADSWORD, ModItems.TITANE_FASTSWORD, ModItems.TITANE_PICKAXE, ModItems.TITANE_AXE,
            ModItems.TITANE_SHOVEL, ModItems.TITANE_RADIUS_HOE, ModItems.TITANE_HAMMER, ModItems.TITANE_EXCAVATOR,
            ModItems.TITANE_BUILDER_WAND, ModItems.TITANE_SEEDPLANTER, ModItems.TITANE_BIG_RING, ModItems.TITANE_MEDIUM_RING,
            ModItems.TITANE_SMALL_RING, ModItems.TITANE_KEY, ModItems.PALADIUM_HELMET, ModItems.PALADIUM_CHESTPLATE,
            ModItems.PALADIUM_LEGGINGS, ModItems.PALADIUM_BOOTS, ModItems.PALADIUM_SWORD, ModItems.PALADIUM_BROADSWORD,
            ModItems.PALADIUM_FASTSWORD, ModItems.PALADIUM_PICKAXE, ModItems.PALADIUM_AXE, ModItems.PALADIUM_SHOVEL,
            ModItems.PALADIUM_RADIUS_HOE, ModItems.PALADIUM_HAMMER, ModItems.PALADIUM_EXCAVATOR, ModItems.PALADIUM_FISHING_ROD,
            ModItems.PALADIUM_BOW, ModItems.PALADIUM_BUILDER_WAND, ModItems.EXTRAPOLATED_BUCKET, ModItems.PALA_APPLE,
            ModItems.PALADIUM_SEEDPLANTER, ModItems.PALADIUM_BIG_RING, ModItems.PALADIUM_MEDIUM_RING, ModItems.PALADIUM_SMALL_RING,
            ModItems.PALADIUM_KEY, ModItems.GREEN_PALADIUM_HELMET, ModItems.GREEN_PALADIUM_CHESTPLATE, ModItems.GREEN_PALADIUM_LEGGINGS,
            ModItems.GREEN_PALADIUM_BOOTS, ModItems.GREEN_PALADIUM_SWORD, ModItems.GREEN_PALADIUM_BROADSWORD,
            ModItems.GREEN_PALADIUM_FASTSWORD, ModItems.GREEN_PALADIUM_PICKAXE, ModItems.GREEN_PALADIUM_AXE,
            ModItems.GREEN_PALADIUM_SHOVEL, ModItems.GREEN_PALADIUM_RADIUS_HOE, ModItems.GREEN_PALADIUM_HAMMER,
            ModItems.GREEN_PALADIUM_EXCAVATOR, ModItems.GREEN_PALADIUM_BUILDER_WAND, ModItems.GREEN_PALADIUM_SEEDPLANTER,
            ModItems.GREEN_PALADIUM_BIG_RING, ModItems.GREEN_PALADIUM_MEDIUM_RING, ModItems.GREEN_PALADIUM_SMALL_RING,
            ModItems.ENDIUM_HELMET, ModItems.ENDIUM_CHESTPLATE, ModItems.ENDIUM_LEGGINGS, ModItems.ENDIUM_BOOTS, ModItems.ENDIUM_SWORD,
            ModItems.ENDIUM_PICKAXE, ModItems.ENDIUM_AXE, ModItems.ENDIUM_SHOVEL, ModItems.ENDIUM_RADIUS_HOE, ModItems.ENDIUM_FISHING_ROD,
            ModItems.ENDIUM_BUILDER_WAND, ModItems.ENDIUM_SEEDPLANTER, ModItems.ENDIUM_BIG_RING, ModItems.ENDIUM_MEDIUM_RING,
            ModItems.ENDIUM_SMALL_RING, ModItems.ENDIUM_NAMETAG, ModItems.ENDIUM_KEY, ModItems.SYMBIOTIC_ARMOR_HELMET,
            ModItems.SYMBIOTIC_ARMOR_CHESTPLATE, ModItems.SYMBIOTIC_ARMOR_LEGGINGS, ModItems.SYMBIOTIC_ARMOR_BOOTS,
            ModItems.INVOKER_HELMET, ModItems.INVOKER_CHESTPLATE, ModItems.INVOKER_LEGGINGS, ModItems.INVOKER_BOOTS,
            ModItems.MIXED_ENDIUM_HELMET, ModItems.MIXED_ENDIUM_CHESTPLATE, ModItems.MIXED_ENDIUM_LEGGINGS, ModItems.MIXED_ENDIUM_BOOTS,
            ModItems.CHRISTMAS_HELMET, ModItems.CHRISTMAS_CHESTPLATE, ModItems.CHRISTMAS_LEGGINGS, ModItems.CHRISTMAS_BOOTS,
            ModItems.TOURNAMENT_BLUE_HELMET, ModItems.TOURNAMENT_BLUE_CHESTPLATE, ModItems.TOURNAMENT_BLUE_LEGGINGS,
            ModItems.TOURNAMENT_BLUE_BOOTS, ModItems.TOURNAMENT_BLUE_SWORD, ModItems.TOURNAMENT_RED_HELMET,
            ModItems.TOURNAMENT_RED_CHESTPLATE, ModItems.TOURNAMENT_RED_LEGGINGS, ModItems.TOURNAMENT_RED_BOOTS,
            ModItems.TOURNAMENT_RED_SWORD, ModItems.SCUBA_HELMET, ModItems.SLIMY_HELMET, ModItems.CAVE_HELMET, ModItems.JUMP_CHEST,
            ModItems.JETPACK, ModItems.TRAVEL_LEGGINGS, ModItems.TRAVEL_BOOTS, ModItems.ROLLER_SKATES, ModItems.WEIGHTED_BOOTS,
            ModItems.GOD_PICKAXE, ModItems.GOD_SMELT_UPGRADE, ModItems.GOD_WIDE_UPGRADE, ModItems.OBSIDIAN_PICKAXE, ModItems.LUCKY_SWORD,
            ModItems.ENDIUM_GAUNTLET, ModItems.INFINITE_GAUNTLET, ModItems.GRAPPLE, ModItems.SPIDER_GLOVE, ModItems.GOLEM_SPAWNER,
            ModItems.WITHER_SKULL_FRAGMENT, ModItems.SPACE_BURGER, ModItems.LUCKY_BEANS,
            ModItems.IMPERFECT_PURIFITE, ModItems.MEDIUM_PURIFITE, ModItems.AWESOME_PURIFITE, ModItems.PERFECT_PURIFITE,
            ModItems.DIVINE_PURIFITE, ModItems.CORRUPTED_TICKET, ModItems.CORRUPTED_POWDER, ModItems.SYMBIOTIUM,
            ModItems.CORRUPTED_CHRONOMETER, ModItems.CORRUPTED_PARASITE, ModItems.CORRUPTED_STEEL_PLATE, ModItems.CORRUPTED_SKULL,
            ModItems.CORRUPTED_SWORD, ModItems.CORRUPTED_FREEZE_POTION, ModItems.CORRUPTED_POTION, ModItems.ENDIUM_BATTERY,
            ModItems.AUTO_REPAIR_MODIFIER, ModItems.FLAME_MODIFIER, ModItems.SMELT_MODIFIER, ModItems.KNOCKBACK_MODIFIER,
            ModItems.SPEED_MODIFIER, ModItems.FORTUNE_MODIFIER, ModItems.DAMAGE_MODIFIER, ModItems.VOIDSTONE, ModItems.MINAGE_VOIDSTONE, ModItems.MAGIC_POTION,
            ModItems.CORRUPTION_IMMUNITY_POTION, ModItems.PREMIUM_XP_BOTTLE, ModItems.JOB_QUEST_POTION, ModItems.POWER_POTION, ModItems.DOUBLE_XP_POTION, ModItems.CRAZY_MINER_POTION, ModItems.X10_XP_POTION, ModItems.MORE_UPGRADE_MODIFIER,
            ModItems.WITHER_DUST);

    public static final RegistryObject<CreativeModeTab> RE_PALAMOD = TABS.register("re_palamod", () -> CreativeModeTab.builder()
            .title(Component.translatable("item_group.repalamod.re_palamod"))
            .icon(() -> new ItemStack(ModBlocks.PALADIUM_SET.block().get()))
            .displayItems((parameters, output) -> {
                ModBlocks.JOINERY.forEach(wood -> Stream.of(wood.door(), wood.trapdoor(), wood.sign(), wood.boat()).forEach(entry -> output.accept(entry.get())));
                CONTENT.forEach(entry -> output.accept(entry.get()));
                ModBlocks.DRAWERS.forEach(entry -> output.accept(entry.get()));
            })
            .withSearchBar()
            .build());

    public static final RegistryObject<CreativeModeTab> DECORATION = TABS.register("decoration", () -> CreativeModeTab.builder()
            .title(Component.translatable("item_group.repalamod.decoration"))
            .icon(() -> new ItemStack(DecorBlocks.get("chiseled_gold_masonry")))
            .withTabsBefore(RE_PALAMOD.getId())
            .displayItems((parameters, output) -> DecorBlocks.all().values().forEach(block -> output.accept(block.get())))
            .build());

    private ModTabs() {}

    @SubscribeEvent
    public static void addOperatorItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.OP_BLOCKS && event.hasPermissions()) event.accept(ModItems.ADMIN_RADIO);
    }
}
