package net.mew.repalamod.content.alignment;

import net.mew.repalamod.content.faction.Faction.Claim;
import net.mew.repalamod.content.faction.Factions;
import net.mew.repalamod.registry.DecorBlocks;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Arrays;

/** The place where each side starts: a round floor with the nexus in the middle, a temple for the Order, a works for the Chaos. */
final class Camps {
    private static final int RADIUS = 11, SLOPE = 17, HEIGHT = 16, CLEARED = 40, ROOTS = 30;
    /** Ten minutes of somebody around. */
    private static final int LIVED_IN = 12_000;

    private Camps() {}

    /** No house, no village, no land of a faction. */
    static boolean isFree(ServerLevel level, ChunkPos camp) {
        for (int x = camp.x - Alignments.CORE; x <= camp.x + Alignments.CORE; x++) for (int z = camp.z - Alignments.CORE; z <= camp.z + Alignments.CORE; z++) {
            ChunkPos chunk = new ChunkPos(x, z);
            if (level.getChunk(x, z).getInhabitedTime() > LIVED_IN || Factions.of(level.getServer()).at(new Claim(level.dimension(), x, z)) != null) return false;
            if (!level.structureManager().startsForStructure(chunk, structure -> structure.step() == GenerationStep.Decoration.SURFACE_STRUCTURES).isEmpty()) return false;
        }
        return true;
    }

    private static boolean ground(BlockState state) {
        return !state.isAir() && !state.canBeReplaced() && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS) && state.getFluidState().isEmpty();
    }

    private static int surface(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
        while (pos.getY() > level.getMinBuildHeight() + 1 && !ground(level.getBlockState(pos))) pos.move(0, -1, 0);
        return pos.getY();
    }

    /** Gives the height of the floor. */
    static int build(ServerLevel level, Alignment side, BlockPos middle) {
        int[] heights = new int[25];
        for (int i = 0; i < heights.length; i++) heights[i] = surface(level, middle.getX() + (i % 5 - 2) * 5, middle.getZ() + (i / 5 - 2) * 5);
        Arrays.sort(heights);
        int floor = Mth.clamp(heights[heights.length / 2], level.getSeaLevel(), level.getMaxBuildHeight() - HEIGHT - 8);
        BlockPos center = middle.atY(floor);
        level(level, center);
        if (side == Alignment.ORDER) order(level, center);
        else chaos(level, center, RandomSource.create(center.asLong()));
        return floor;
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }

    private static Block decor(String id) {
        return DecorBlocks.get(id);
    }

    private static double far(int x, int z) {
        return Math.sqrt(x * x + z * z);
    }

    /** Flat under the camp, then a slope up or down to the land around it. */
    private static void level(ServerLevel level, BlockPos center) {
        for (int x = -SLOPE; x <= SLOPE; x++) for (int z = -SLOPE; z <= SLOPE; z++) {
            double far = far(x, z);
            if (far > SLOPE + 0.5) continue;
            int rise = (int) Math.max(0, far - RADIUS);
            BlockPos foot = center.offset(x, 0, z);
            for (int y = rise + 1; y <= CLEARED; y++) if (!level.getBlockState(foot.above(y)).isAir()) set(level, foot.above(y), Blocks.AIR.defaultBlockState());
            BlockState top = level.getBiome(foot).value().coldEnoughToSnow(foot) ? Blocks.SNOW_BLOCK.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
            for (int y = -rise; y >= -ROOTS - rise; y--) {
                BlockPos at = foot.above(y);
                if (ground(level.getBlockState(at))) break;
                set(level, at, y == -rise ? top : y > -rise - 3 ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState());
            }
        }
    }

    private static void prop(ServerLevel level, BlockPos pos, Block block, Direction facing) {
        set(level, pos, block.defaultBlockState().setValue(CampPropBlock.FACING, facing));
    }

    private static void column(ServerLevel level, BlockPos foot, int height, Block bottom, Block body, Block top) {
        for (int y = 1; y <= height; y++) set(level, foot.above(y), (y == 1 ? bottom : y == height ? top : body).defaultBlockState());
    }

    /** White marble and gold: a ring of columns under an open roof, and two fountains. */
    private static void order(ServerLevel level, BlockPos center) {
        Block marble = decor("order_marble"), raw = decor("raw_order_marble"), eye = decor("optical_order_marble"), gold = decor("gold_pattern_marble"), roof = decor("order_roof");
        for (int x = -RADIUS; x <= RADIUS; x++) for (int z = -RADIUS; z <= RADIUS; z++) {
            double far = far(x, z);
            if (far > RADIUS + 0.4) continue;
            Block floor = far > 10 ? raw : far > 9 ? gold : far < 2.6 ? eye : Math.abs(x) <= 1 || Math.abs(z) <= 1 ? gold : (x + z & 1) == 0 ? marble : raw;
            set(level, center.offset(x, 0, z), floor.defaultBlockState());
            // the roof is a ring: the sky stays open over the nexus
            if (far > 7.6 && far <= 10.4) set(level, center.offset(x, 8, z), marble.defaultBlockState());
            if (far > 8.2 && far <= 9.8) set(level, center.offset(x, 9, z), roof.defaultBlockState());
        }
        for (int i = 0; i < 12; i++) {
            double angle = Math.PI * 2 * (i + 0.5) / 12;
            int x = (int) Math.round(Math.cos(angle) * 9), z = (int) Math.round(Math.sin(angle) * 9);
            column(level, center.offset(x, 0, z), 7, gold, marble, Blocks.SEA_LANTERN);
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            // between the two columns of each gate, seen from outside and from inside
            BlockPos lintel = center.relative(side, 9).above(7);
            for (int i = -2; i <= 2; i++) set(level, lintel.relative(side.getClockWise(), i), marble.defaultBlockState());
            for (int i = -1; i <= 1; i += 2) prop(level, lintel.relative(side).relative(side.getClockWise(), i), ModBlocks.ORDER_SMALL_BANNER.get(), side);
            prop(level, lintel.relative(side.getOpposite()), ModBlocks.ORDER_BANNER.get(), side.getOpposite());
        }
        for (int i = -1; i <= 1; i += 2) prop(level, center.offset(5 * i, 1, 0), ModBlocks.ORDER_FOUNTAIN.get(), i < 0 ? Direction.EAST : Direction.WEST);
        prop(level, center.above(), ModBlocks.ORDER_NEXUS.get(), Direction.SOUTH);
    }

    /** Rust and green light: tanks of every height, grates over the slime, machines and pipes. */
    private static void chaos(ServerLevel level, BlockPos center, RandomSource random) {
        Block metal = decor("chaos_metal"), plate = decor("chaos_metal_block"), scrap = decor("chaos_metal_scrap"), dirty = decor("dirty_chaos_metal"), grate = decor("chaos_grate"), scum = decor("chaos_scum");
        for (int x = -RADIUS; x <= RADIUS; x++) for (int z = -RADIUS; z <= RADIUS; z++) {
            double far = far(x, z);
            if (far > RADIUS + 0.4) continue;
            boolean path = Math.abs(x) <= 1 || Math.abs(z) <= 1;
            Block floor = far > 10 ? scrap : far < 2.6 ? plate : far > 5.5 && far < 8 && !path ? grate : random.nextInt(4) == 0 ? dirty : path ? plate : metal;
            set(level, center.offset(x, 0, z), floor.defaultBlockState());
            if (floor == grate) set(level, center.offset(x, -1, z), scum.defaultBlockState());
        }
        for (int i = 0; i < 12; i++) {
            double angle = Math.PI * 2 * (i + 0.5) / 12;
            BlockPos foot = center.offset((int) Math.round(Math.cos(angle) * 9), 0, (int) Math.round(Math.sin(angle) * 9));
            if (i % 3 == 1) {
                // a tank, between two heaps of scrap
                int height = 5 + random.nextInt(4);
                column(level, foot, height, decor("chaos_tank"), decor("chaos_tank_middle"), decor("chaos_tank_top"));
                set(level, foot.above(height + 1), plate.defaultBlockState());
            } else {
                column(level, foot, 7, plate, scrap, decor("chaos_porthole"));
                set(level, foot.above(8), metal.defaultBlockState());
            }
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos lintel = center.relative(side, 9).above(8);
            for (int i = -2; i <= 2; i++) set(level, lintel.relative(side.getClockWise(), i), (i == 0 ? plate : metal).defaultBlockState());
            for (int i = -1; i <= 1; i += 2) prop(level, lintel.relative(side).relative(side.getClockWise(), i), ModBlocks.CHAOS_SMALL_BANNER.get(), side);
            prop(level, lintel.relative(side.getOpposite()), ModBlocks.CHAOS_BANNER.get(), side.getOpposite());
        }
        for (int i = -1; i <= 1; i += 2) {
            Direction facing = i < 0 ? Direction.EAST : Direction.WEST;
            prop(level, center.offset(5 * i, 1, 0), ModBlocks.CHAOS_GENERATOR.get(), facing);
            for (int z = -1; z <= 1; z += 2) prop(level, center.offset(5 * i, 1, z), ModBlocks.CHAOS_TUBES.get(), facing);
        }
        prop(level, center.above(), ModBlocks.CHAOS_NEXUS.get(), Direction.SOUTH);
    }
}
