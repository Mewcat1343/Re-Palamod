package net.mew.repalamod.content.expedition;

import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.registry.DecorBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The blocks of each dungeon, among those that carry its name on Paladium. */
public enum RoomTheme {
    NIMBRIA("large_frost_stone_bricks", "cracked_large_frost_stone_bricks", "frost_stone_bricks", "chiseled_frost_stone", "orange_dark_frost_tiles", "orange_crystal_lamp"),
    TALIKUS("talikus_mossy_jungle_rock_bricks", "talikus_partially_mossy_dirt", "talikus_jungle_rock_bricks", "talikus_mossy_log", "talikus_zigzag_polished_jungle_rock", "talikus_bioluminescent_fruit"),
    VITALYS("vitalys_red_tiles", "vitalys_soil", "vitalys_red_bricks", "vitalys_blue_bricks", "vitalys_mixed_tile_1", null),
    MANELIOS("sea_stone_bricks", "mossy_sea_stone_bricks", "polished_sea_stone", "polished_gold_masonry", "gilded_sea_stone", null);

    private final String floor, worn, wall, pillar, trim, light;

    RoomTheme(String floor, String worn, String wall, String pillar, String trim, String light) {
        this.floor = floor;
        this.worn = worn;
        this.wall = wall;
        this.pillar = pillar;
        this.trim = trim;
        this.light = light;
    }

    Block floor() {
        return DecorBlocks.get(floor);
    }

    Block worn() {
        return DecorBlocks.get(worn);
    }

    Block wall() {
        return DecorBlocks.get(wall);
    }

    Block pillar() {
        return DecorBlocks.get(pillar);
    }

    Block trim() {
        return DecorBlocks.get(trim);
    }

    Block light() {
        return light != null ? DecorBlocks.get(light) : this == MANELIOS ? Blocks.SEA_LANTERN : Blocks.SHROOMLIGHT;
    }

    Block stairs() {
        return DecorBlocks.get(switch (this) {
            case NIMBRIA -> "frost_stone_bricks_stairs";
            case TALIKUS -> "talikus_jungle_rock_bricks_stairs";
            case VITALYS -> "vitalys_red_bricks_stairs";
            case MANELIOS -> "sea_stone_bricks_stairs";
        });
    }

    Block banner() {
        return switch (this) {
            case NIMBRIA -> Blocks.ORANGE_WALL_BANNER;
            case TALIKUS -> Blocks.GREEN_WALL_BANNER;
            case VITALYS -> Blocks.RED_WALL_BANNER;
            case MANELIOS -> Blocks.CYAN_WALL_BANNER;
        };
    }

    String jar() {
        return this == NIMBRIA ? "jar_dwarven" : this == MANELIOS ? "jar_special" : "dungeon_jar";
    }

    static RoomTheme of(BossKind dungeon) {
        return valueOf(dungeon.name());
    }
}
