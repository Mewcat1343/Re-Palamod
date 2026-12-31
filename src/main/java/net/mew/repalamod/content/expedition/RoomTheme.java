package net.mew.repalamod.content.expedition;

import net.mew.repalamod.registry.DecorBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The blocks of a whole expedition. */
public enum RoomTheme {
    FROST("frost_stone_bricks", "cracked_frost_stone_bricks", "dark_frost_tiles", "chiseled_frost_stone", "blue_dark_frost_tiles", "blue_crystal_lamp"),
    SEA("sea_stone_bricks", "mossy_sea_stone_bricks", "sea_stone", "gilded_sea_stone", "polished_sea_stone", null),
    BISMUTH("bismuth_bricks", "bismuth_stone", "dark_bismuth_stone", "bismuth_column_2", "bismuth_panel", "green_crystal_lamp"),
    DWARVEN("dwarven_tiles", "dwarven_stone", "dwarven_stone", "dwarven_gold_column_1", "dwarven_gold_stone", "orange_crystal_lamp"),
    CHAOS("chaos_metal", "dirty_chaos_metal", "chaos_metal_scrap", "chaos_metal_block", "chaos_grate", "purple_crystal_lamp"),
    VIKING("paving", "worn_paving", "old_bricks", "red_pillar", "wood_wall", "orange_crystal_lamp"),
    CRYPT("gray_cobble", "mossy_gray_cobble", "dark_rock", "stacked_bones", "skull_wall", "green_crystal_lamp");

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
        return light == null ? Blocks.SEA_LANTERN : DecorBlocks.get(light);
    }
}
