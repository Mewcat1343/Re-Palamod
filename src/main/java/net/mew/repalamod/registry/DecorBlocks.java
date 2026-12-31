package net.mew.repalamod.registry;

import net.mew.repalamod.content.block.ModStairBlock;
import net.mew.repalamod.content.decor.FacingBlock;
import net.mew.repalamod.content.decor.RugBlock;
import net.mew.repalamod.content.decor.TileBlock;
import net.mew.repalamod.content.decor.TileCarpetBlock;
import net.mew.repalamod.content.dungeon.JarBlock;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraftforge.registries.RegistryObject;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Building blocks without a power. One is crafted for each family; the stonecutter turns it into the others. The lines
 * ending in "Set" also give a slab, stairs and a wall.
 */
public final class DecorBlocks {
    private static final Map<String, RegistryObject<Block>> ALL = new LinkedHashMap<>();

    static {
        // table
        metal("legacy_paladium");
        metal("legacy_green_paladium");
        metal("legacy_endium");
        stone("aztec_stone_1");
        stone("aztec_stone_2");
        stone("aztec_stone_3");
        stone("aztec_stone_4");
        stone("aztec_stone_5");
        stone("aztec_stone_6");
        stone("aztec_stone_7");
        stoneSet("aztec_stone_8");
        stone("aztec_stone_9");
        stone("aztec_stone_10");
        stone("aztec_stone_11");
        stone("aztec_stone_12");
        stoneSet("aztec_stone_13");
        stone("aztec_stone_14");
        stone("inca_stone_1");
        stone("inca_stone_2");
        stoneSet("inca_stone_3");
        stone("inca_stone_4");
        stone("inca_stone_5");
        stone("mayan_stone_1");
        stone("mayan_stone_2");
        stone("mayan_stone_3");
        stone("mayan_stone_4");
        stone("mayan_stone_5");
        stone("mayan_stone_6");
        stone("mayan_stone_7");
        stone("mayan_stone_8");
        stone("mayan_stone_9");
        stone("mayan_stone_10");
        stone("mayan_stone_11");
        stone("mayan_stone_12");
        stone("mayan_stone_13");
        stoneSet("mayan_stone_14");
        stone("mayan_stone_15");
        stone("mayan_stone_16");
        stone("mayan_stone_17");
        stone("mayan_stone_18");
        stone("mayan_stone_19");
        stone("mayan_stone_20");
        stone("mayan_stone_21");
        stoneSet("mayan_stone_22");
        stone("mayan_stone_23");
        stoneSet("mayan_stone_24");
        stone("gothic_stone_1");
        stone("gothic_stone_2");
        stone("gothic_stone_3");
        stone("gothic_stone_4");
        stoneSet("gothic_stone_5");
        stone("gothic_stone_6");
        stone("gothic_stone_7");
        stone("gothic_stone_8");
        stone("gothic_stone_9");
        stoneSet("cathedral_stone_1");
        stoneSet("cathedral_stone_2");
        stone("cathedral_stone_3");
        stone("cathedral_stone_4");
        stone("cathedral_stone_5");
        stone("cathedral_stone_6");
        stoneSet("medieval_plaster_1");
        stone("medieval_plaster_2");
        stone("medieval_plaster_3");
        stoneSet("medieval_plaster_4");
        stoneSet("medieval_plaster_5");
        stoneSet("medieval_plaster_6");
        stone("medieval_plaster_7");
        stone("draconic_stone_1");
        stone("draconic_stone_2");
        stone("draconic_stone_3");
        stone("draconic_stone_4");
        stone("draconic_stone_5");
        stone("draconic_stone_6");
        stone("draconic_stone_7");
        stoneSet("draconic_stone_8");
        stoneSet("dwarven_stone");
        stone("dwarven_carving_1");
        stone("dwarven_carving_2");
        stone("dwarven_carving_3");
        stone("dwarven_carving_4");
        stone("dwarven_carving_5");
        stone("dwarven_carving_6");
        stone("dwarven_carving_7");
        stone("dwarven_column_1");
        stone("dwarven_column_2");
        stone("dwarven_gold_column_1");
        stone("dwarven_gold_column_2");
        stone("dwarven_ornament_1");
        stone("dwarven_ornament_2");
        stoneSet("dwarven_gold_stone");
        facing("dwarven_statue_1_bottom");
        facing("dwarven_statue_1_top");
        facing("dwarven_statue_2_bottom");
        facing("dwarven_statue_2_top");
        facing("dwarven_statue_3_bottom");
        facing("dwarven_statue_3_top");
        facing("dwarven_statue_4_bottom");
        facing("dwarven_statue_4_top");
        stone("dwarven_pattern_1");
        stone("dwarven_pattern_2");
        stone("dwarven_pattern_3");
        stone("dwarven_pattern_4");
        stoneSet("dwarven_tiles");
        tile("dwarven_floor");
        tile("dark_dwarven_floor");
        carpet("dwarven_carpet");
        carpet("dwarven_carpet_checked");
        carpet("dwarven_carpet_knot");
        carpet("dwarven_carpet_framed");
        stoneSet("bismuth_stone");
        stoneSet("bismuth_bricks");
        stoneSet("dark_bismuth_stone");
        stone("bismuth_panel");
        stone("bismuth_column_1");
        stone("bismuth_column_2");
        stoneSet("brown_calcite");
        stoneSet("light_brown_calcite");
        stoneSet("dark_brown_calcite");
        stone("veined_brown_calcite");
        tile("blue_tiles");
        tile("ornate_tiles");
        tile("carved_tiles");
        stoneSet("sea_stone");
        stoneSet("polished_sea_stone");
        stoneSet("sea_stone_bricks");
        stone("cracked_sea_stone_bricks");
        stone("mossy_sea_stone_bricks");
        stone("coral_sea_stone");
        stone("polished_coral_sea_stone");
        stone("gilded_sea_stone");
        stone("gilded_sea_stone_tiles");
        soft("blue_sea_coral");
        soft("red_sea_coral");
        soft("yellow_sea_coral");
        soft("sea_moss");
        stoneSet("gold_masonry_bricks");
        stoneSet("gold_roof");
        stoneSet("gold_masonry_tiles");
        stone("polished_gold_masonry");
        stone("chiseled_gold_masonry");
        stone("silver_cage");
        stone("pure_gold_masonry");
        stoneSet("frost_stone");
        stone("polished_frost_stone");
        stoneSet("frost_stone_bricks");
        stone("cracked_frost_stone_bricks");
        stone("patterned_frost_stone_bricks");
        stone("large_frost_stone_bricks");
        stone("cracked_large_frost_stone_bricks");
        stone("chiseled_frost_stone");
        stoneSet("dark_frost_stone");
        stone("polished_dark_frost_stone");
        stoneSet("dark_frost_tiles");
        stone("mixed_dark_frost_tiles");
        lamp("blue_crystal_lamp");
        stone("blue_dark_frost_tiles");
        glow("blue_gem_frost_stone");
        lamp("green_crystal_lamp");
        stone("green_dark_frost_tiles");
        glow("green_gem_frost_stone");
        lamp("orange_crystal_lamp");
        stone("orange_dark_frost_tiles");
        glow("orange_gem_frost_stone");
        lamp("purple_crystal_lamp");
        stone("purple_dark_frost_tiles");
        glow("purple_gem_frost_stone");
        glow("red_gem_frost_stone");
        stone("runic_dark_frost_tiles");
        glow("amethyst_gem_frost_stone");
        glow("endium_gem_frost_stone");
        glow("paladium_gem_frost_stone");
        stoneSet("order_marble");
        stone("raw_order_marble");
        stone("optical_order_marble");
        stone("gold_pattern_marble");
        stoneSet("gilded_slate");
        stone("gilded_slate_bricks");
        stoneSet("order_roof");
        metalSet("chaos_metal");
        metal("chaos_metal_block");
        metalSet("chaos_metal_scrap");
        metal("dirty_chaos_metal");
        metal("chaos_grate");
        metal("chaos_scum");
        lamp("chaos_tank");
        lamp("chaos_tank_top");
        lamp("chaos_tank_middle");
        lamp("chaos_porthole");
        stoneSet("light_rock");
        stone("cracked_light_rock");
        stoneSet("light_orcish_rock");
        stone("cracked_light_orcish_rock");
        stoneSet("light_viking_rock");
        stone("cracked_light_viking_rock");
        stoneSet("dark_rock");
        stone("cracked_dark_rock");
        stoneSet("dark_orcish_rock");
        stone("cracked_dark_orcish_rock");
        stoneSet("dark_viking_rock");
        stone("cracked_dark_viking_rock");
        stoneSet("red_marble");
        stoneSet("paving");
        stone("worn_paving");
        stoneSet("large_bricks_1");
        stone("large_bricks_2");
        stoneSet("old_bricks");
        stoneSet("gray_cobble");
        stoneSet("brown_cobble");
        stone("mossy_gray_cobble");
        stone("mossy_brown_cobble");
        stone("flagstone_wall");
        stone("orc_rock");
        stone("carved_rune_stone");
        stone("gold_rune_stone");
        stone("bone_wall_1");
        stone("bone_wall_2");
        stone("bone_wall_3");
        stone("stacked_bones");
        stone("mixed_bones");
        stone("skull_wall");
        woodSet("carved_wood_1");
        woodSet("carved_wood_2");
        wood("library_panel_1");
        wood("library_panel_2");
        wood("library_panel_3");
        wood("library_panel_4");
        wood("library_panel_5");
        books("old_library");
        woodSet("wood_wall");
        wood("red_pillar");
        wood("blue_viking_panel");
        wood("ornate_red_viking_panel");
        wood("red_viking_panel");
        wood("dark_viking_panel");
        wood("oak_viking_panel");
        soft("dark_sand");
        soft("gray_sand");
        soft("red_dirt");
        soft("deep_red_dirt");
        soft("dry_grass_block");
        soft("dry_clay_grass_block");
        soft("patchy_grass_block");
        soft("snowy_patchy_grass_block");
        soft("trodden_snow");
        soft("clear_ice");
        rug("red_carpet");
        carpet("paladium_carpet");
        tilecarpet("big_paladium_carpet");
        // the dungeon of Talikus
        stoneSet("talikus_jungle_rock");
        stone("talikus_mossy_jungle_rock");
        stoneSet("talikus_jungle_rock_bricks");
        stone("talikus_mossy_jungle_rock_bricks");
        stone("talikus_chiseled_polished_jungle_rock");
        stone("talikus_zigzag_polished_jungle_rock");
        woodSet("talikus_planks");
        wood("talikus_mossy_planks");
        wood("talikus_cracked_planks");
        wood("talikus_planks_tiles");
        wood("talikus_chiseled_planks_1");
        lamp("talikus_planks_vegetal_lantern");
        lamp("talikus_bioluminescent_fruit");
        wood("talikus_log");
        wood("talikus_mossy_log");
        soft("talikus_grassy_leaves_1");
        soft("talikus_mossy_leaves_1");
        soft("talikus_grass");
        soft("talikus_mossy_grass");
        soft("talikus_dirt");
        soft("talikus_polished_dirt");
        soft("talikus_dirt_bricks");
        soft("talikus_partially_grassy_dirt");
        soft("talikus_partially_mossy_dirt");
        // the dungeon of Vitalys
        stoneSet("vitalys_red_bricks");
        stone("vitalys_red_tiles");
        stoneSet("vitalys_blue_bricks");
        stone("vitalys_blue_tiles");
        stone("vitalys_mixed_tile_1");
        stone("vitalys_mixed_tile_2");
        stone("vitalys_scarlet_marble");
        soft("vitalys_soil");
        jar("dungeon_jar");
        jar("jar_dwarven");
        jar("jar_special");
        // end
    }

    private DecorBlocks() {}

    /** Reads the table: the blocks must be known before the game asks for them. */
    public static void load() {}

    /** In the order of the creative tab. */
    public static Map<String, RegistryObject<Block>> all() {
        return Collections.unmodifiableMap(ALL);
    }

    public static Block get(String id) {
        return ALL.get(id).get();
    }

    private static void jar(String id) {
        add(id, JarBlock::new);
    }

    private static void add(String id, Supplier<Block> factory) {
        ALL.put(id, ModBlocks.register(id, Rarity.COMMON, factory));
    }

    private static Properties hard(SoundType sound, float hardness) {
        return Properties.of().sound(sound).strength(hardness, 6.0F).requiresCorrectToolForDrops();
    }

    private static void set(String id, Supplier<Properties> properties) {
        add(id, () -> new Block(properties.get()));
        RegistryObject<Block> block = ALL.get(id);
        add(id + "_slab", () -> new SlabBlock(properties.get()));
        add(id + "_stairs", () -> new ModStairBlock(block, properties.get()));
        add(id + "_wall", () -> new WallBlock(properties.get().forceSolidOn()));
    }

    private static void stone(String id) {
        add(id, () -> new Block(hard(SoundType.STONE, 1.5F)));
    }

    private static void stoneSet(String id) {
        set(id, () -> hard(SoundType.STONE, 1.5F));
    }

    private static void metal(String id) {
        add(id, () -> new Block(hard(SoundType.METAL, 3.0F)));
    }

    private static void metalSet(String id) {
        set(id, () -> hard(SoundType.METAL, 3.0F));
    }

    private static Properties planks() {
        return Properties.of().sound(SoundType.WOOD).strength(2.0F, 3.0F).ignitedByLava();
    }

    private static void wood(String id) {
        add(id, () -> new Block(planks()));
    }

    private static void woodSet(String id) {
        set(id, DecorBlocks::planks);
    }

    /** Counts for the enchanting table, by its tag. */
    private static void books(String id) {
        wood(id);
    }

    private static void soft(String id) {
        add(id, () -> new Block(Properties.of().sound(SoundType.GRAVEL).strength(0.6F)));
    }

    private static void lamp(String id) {
        add(id, () -> new Block(Properties.of().sound(SoundType.GLASS).strength(0.6F).lightLevel(state -> 15)));
    }

    private static void glow(String id) {
        add(id, () -> new Block(hard(SoundType.STONE, 1.5F).lightLevel(state -> 7)));
    }

    /** Four of them make one picture. */
    private static void tile(String id) {
        add(id, () -> new TileBlock(hard(SoundType.STONE, 1.5F)));
    }

    private static Properties wool() {
        return Properties.of().sound(SoundType.WOOL).strength(0.1F).ignitedByLava();
    }

    private static void carpet(String id) {
        add(id, () -> new CarpetBlock(wool()));
    }

    private static void tilecarpet(String id) {
        add(id, () -> new TileCarpetBlock(wool()));
    }

    /** Its border runs around the whole carpet. */
    private static void rug(String id) {
        add(id, () -> new RugBlock(wool()));
    }

    private static void facing(String id) {
        add(id, () -> new FacingBlock(hard(SoundType.STONE, 1.5F)));
    }
}
