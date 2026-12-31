package net.mew.repalamod.content.expedition;

import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.registry.DecorBlocks;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * What stands in the corners of a hall: props and vanilla furniture of the job the dungeon belongs to. Four corners for each, given as
 * layers from the ground up; a layer is four rows of four letters, the first of them against both walls.
 */
final class HallDecor {
    static final int WIDE = 4;

    private static final String[][] NIMBRIA = {
            {"bls./B.../a.../..../", "wL../..../..../..../", "w.../..../..../..../"},
            {"rpo./orB./m.../..../", "pr../o.../..../..../", "r.../..../..../..../"},
            {"kddk/dtd./dd../k.../", "..../.T../..../..../"},
            {"cxC./xm../c.../..../", "C.../x.../..../..../", "x.../..../..../..../"}};
    private static final String[][] TALIKUS = {
            {"mmm./mmf./mf../..../", "AaA./af../A.../..../"},
            {"hhB./hMc./P.../..../", "hJ../B.../..../..../"},
            {"mlf./l.../f.../..../", "ll../l.../..../..../", "ll../l.../..../..../", "vvv./vvv./vv../..../", "vv../v.../..../..../"},
            {"RRk./RR../k.../..../", "Cf../f.../..../..../", "b.../..../..../..../"}};
    private static final String[][] VITALYS = {
            {"bnb./nS../b.../..../", "nb../w.../..../..../", "S.../..../..../..../"},
            {"tBF./B.../G.../..../", "tL../k.../..../..../", "w.../..../..../..../"},
            {"yyy./yy../y.../..../", "Nfr./fr../r.../..../", "g.../..../..../..../"},
            {"mkm./k.../m.../..../", "S.S./..../S.../..../"}};
    private static final String[][] MANELIOS = {
            {"BwB./B.../w.../..../", "b.k./b.../..../..../"},
            {"uru./eo../r.../..../", "es../r.../..../..../", "u.../..../..../..../"},
            {"BBl./B.../k.../..../", "yB../B.../..../..../", "B.../y.../..../..../"},
            {"Gcp./G.../p.../..../", "cG../k.../..../..../"}};

    private HallDecor() {}

    /** The layers of one corner. */
    static String[] corner(BossKind kind, int corner) {
        String[][] corners = switch (kind) {
            case NIMBRIA -> NIMBRIA;
            case TALIKUS -> TALIKUS;
            case MANELIOS -> MANELIOS;
            default -> VITALYS;
        };
        return corners[corner];
    }

    /** {@code look} is the way out of the corner. */
    static BlockState state(BossKind kind, char letter, Direction look) {
        return switch (kind) {
            case NIMBRIA -> nimbria(letter, look);
            case TALIKUS -> talikus(letter);
            case MANELIOS -> manelios(letter, look);
            default -> vitalys(letter, look);
        };
    }

    private static BlockState nimbria(char letter, Direction look) {
        return switch (letter) {
            case 'a' -> turned(Blocks.ANVIL, look);
            case 'b' -> turned(Blocks.BLAST_FURNACE, look).setValue(BlockStateProperties.LIT, true);
            case 'l' -> of(Blocks.LAVA_CAULDRON);
            case 's' -> of(Blocks.SMITHING_TABLE);
            case 'B' -> of(Blocks.BARREL);
            case 'L' -> of(Blocks.LANTERN);
            case 'w' -> of(Blocks.POLISHED_BLACKSTONE_BRICKS);
            case 'r' -> of(Blocks.RAW_IRON_BLOCK);
            case 'o' -> decor("orange_gem_frost_stone");
            case 'p' -> decor("paladium_gem_frost_stone");
            case 'm' -> decor("amethyst_gem_frost_stone");
            case 'c' -> decor("blue_crystal_lamp");
            case 'C' -> decor("purple_crystal_lamp");
            case 'x' -> of(Blocks.AMETHYST_CLUSTER);
            case 'k' -> candle(Blocks.ORANGE_CANDLE);
            case 'd' -> decor("dwarven_carpet");
            case 't' -> turned(DecorBlocks.get("dwarven_statue_1_bottom"), look);
            default -> turned(DecorBlocks.get("dwarven_statue_1_top"), look);
        };
    }

    private static BlockState talikus(char letter) {
        return switch (letter) {
            case 'm' -> of(Blocks.MOSS_BLOCK);
            case 'A' -> of(Blocks.FLOWERING_AZALEA);
            case 'a' -> of(Blocks.AZALEA);
            case 'f' -> of(Blocks.MOSS_CARPET);
            case 'h' -> of(Blocks.HAY_BLOCK);
            case 'B' -> of(Blocks.BARREL);
            case 'M' -> of(Blocks.MELON);
            case 'P' -> of(Blocks.PUMPKIN);
            case 'J' -> of(Blocks.JACK_O_LANTERN);
            case 'c' -> of(Blocks.COMPOSTER).setValue(BlockStateProperties.LEVEL_COMPOSTER, 5);
            case 'l' -> decor("talikus_mossy_log");
            case 'v' -> decor("talikus_mossy_leaves_1");
            case 'R' -> decor("talikus_mossy_jungle_rock");
            case 'C' -> decor("talikus_chiseled_polished_jungle_rock");
            case 'k' -> candle(Blocks.GREEN_CANDLE);
            default -> decor("talikus_bioluminescent_fruit");
        };
    }

    private static BlockState vitalys(char letter, Direction look) {
        return switch (letter) {
            case 'b' -> decor("stacked_bones");
            case 'n' -> decor("mixed_bones");
            case 'S' -> of(Blocks.SKELETON_SKULL);
            case 'w' -> of(Blocks.COBWEB);
            case 't' -> of(Blocks.TARGET);
            case 'B' -> of(Blocks.BARREL);
            case 'F' -> of(Blocks.FLETCHING_TABLE);
            case 'G' -> turned(Blocks.GRINDSTONE, look).setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
            case 'L' -> of(Blocks.SOUL_LANTERN);
            case 'y' -> of(Blocks.CRIMSON_NYLIUM);
            case 'N' -> of(Blocks.NETHER_WART_BLOCK);
            case 'f' -> of(Blocks.CRIMSON_FUNGUS);
            case 'r' -> of(Blocks.CRIMSON_ROOTS);
            case 'g' -> of(Blocks.SHROOMLIGHT);
            case 'm' -> decor("vitalys_scarlet_marble");
            default -> candle(Blocks.RED_CANDLE);
        };
    }

    private static BlockState manelios(char letter, Direction look) {
        return switch (letter) {
            case 'B' -> of(Blocks.BOOKSHELF);
            case 'y' -> of(ModBlocks.MYSTICAL_BOOKSHELF.get());
            case 'l' -> turned(Blocks.LECTERN, look);
            case 'w' -> of(Blocks.WATER_CAULDRON).setValue(LayeredCauldronBlock.LEVEL, 3);
            case 'b' -> of(Blocks.BREWING_STAND);
            case 'u' -> decor("blue_sea_coral");
            case 'r' -> decor("red_sea_coral");
            case 'e' -> decor("yellow_sea_coral");
            case 'o' -> decor("sea_moss");
            case 's' -> of(Blocks.SEA_LANTERN);
            case 'G' -> decor("pure_gold_masonry");
            case 'c' -> decor("silver_cage");
            case 'p' -> of(Blocks.DECORATED_POT);
            default -> candle(Blocks.LIGHT_BLUE_CANDLE);
        };
    }

    private static BlockState of(Block block) {
        return block.defaultBlockState();
    }

    private static BlockState decor(String name) {
        return persistent(DecorBlocks.get(name).defaultBlockState());
    }

    static BlockState persistent(BlockState state) {
        return state.hasProperty(BlockStateProperties.PERSISTENT) ? state.setValue(BlockStateProperties.PERSISTENT, true) : state;
    }

    private static BlockState candle(Block candle) {
        return candle.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true);
    }

    private static BlockState turned(Block block, Direction look) {
        BlockState state = block.defaultBlockState();
        return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.setValue(BlockStateProperties.HORIZONTAL_FACING, look) : state;
    }
}
