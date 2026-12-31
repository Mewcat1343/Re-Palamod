package net.mew.repalamod.content.outpost;

import com.mojang.serialization.Codec;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.compass.DungeonLog;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.DecorBlocks;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** A square camp behind a palisade: four gates, four watchtowers, two tents and the totem in the middle. */
public class OutpostFeature extends Feature<NoneFeatureConfiguration> {
    public static final int HALF = 11;
    public static final ResourceLocation CHEST = RepalamodMod.id("chests/outpost");
    private static final int CLEARED = 10, FOUNDATION = 7, MAX_SLOPE = 7, TOWER = 6;

    public OutpostFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!Profiles.server().is(Toggle.OUTPOSTS)) return false;
        WorldGenLevel level = context.level();
        BlockPos center = new BlockPos((context.origin().getX() & ~15) + 8, 0, (context.origin().getZ() & ~15) + 8);
        int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE;
        for (int x = -HALF; x <= HALF; x += HALF) {
            for (int z = -HALF; z <= HALF; z += HALF) {
                int height = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, center.getX() + x, center.getZ() + z) - 1;
                lowest = Math.min(lowest, height);
                highest = Math.max(highest, height);
            }
        }
        if (highest - lowest > MAX_SLOPE || lowest < level.getSeaLevel() - 1) return false;
        BlockPos floor = center.atY((lowest + highest) / 2);
        build(level, context.random(), floor);
        DungeonLog.note(level, floor);
        return true;
    }

    /** {@code floor} is the middle block of the ground of the camp. */
    public static void build(WorldGenLevel level, RandomSource random, BlockPos floor) {
        Block stone = DecorBlocks.get("mayan_stone_14"), rim = DecorBlocks.get("gilded_slate_bricks");
        BlockState log = ModBlocks.DEAD.strippedLog().get().defaultBlockState(), planks = ModBlocks.MAPLE.planks().get().defaultBlockState();
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = -HALF; z <= HALF; z++) {
                for (int y = 1; y <= CLEARED; y++) level.setBlock(floor.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                double distance = Math.sqrt(x * x + z * z);
                boolean path = Math.min(Math.abs(x), Math.abs(z)) <= 1;
                Block ground = distance <= 3.5 ? stone : distance <= OutpostTotemEntity.RADIUS + 0.5 && distance > OutpostTotemEntity.RADIUS - 0.5 ? rim
                        : path || random.nextInt(4) == 0 ? Blocks.DIRT_PATH : random.nextInt(3) == 0 ? Blocks.GRAVEL : Blocks.PACKED_MUD; // no trees grow on these
                level.setBlock(floor.offset(x, 0, z), ground.defaultBlockState(), 2);
                for (int y = 1; y <= FOUNDATION; y++) {
                    BlockPos under = floor.offset(x, -y, z);
                    if (y > 1 && level.getBlockState(under).isSolidRender(level, under)) break;
                    level.setBlock(under, Blocks.DIRT.defaultBlockState(), 2);
                }
                int edge = Math.max(Math.abs(x), Math.abs(z));
                if (edge == HALF && Math.min(Math.abs(x), Math.abs(z)) > 1) {
                    int height = 3 + (Math.floorMod(x + z, 2)) - (random.nextInt(9) == 0 ? 2 : 0);
                    for (int y = 1; y <= height; y++) level.setBlock(floor.offset(x, y, z), log, 2);
                }
            }
        }
        // the gates
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Direction along = side.getClockWise();
            for (int i : new int[] {-2, 2}) {
                BlockPos post = floor.relative(side, HALF).relative(along, i);
                for (int y = 1; y <= 5; y++) level.setBlock(post.above(y), log, 2);
            }
            for (int i = -1; i <= 1; i++) level.setBlock(floor.relative(side, HALF).relative(along, i).above(5), planks, 2);
            level.setBlock(floor.relative(side, HALF).above(4), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), 2);
        }
        for (int x : new int[] {-1, 1}) for (int z : new int[] {-1, 1}) tower(level, random, floor.offset(x * (HALF - 1), 1, z * (HALF - 1)), x, z, log, planks);
        tent(level, random, floor.offset(-5, 1, -5), Blocks.RED_WOOL, Direction.EAST);
        tent(level, random, floor.offset(5, 1, 5), Blocks.ORANGE_WOOL, Direction.WEST);

        // two steps and the totem
        BlockState step = DecorBlocks.get("mayan_stone_14_stairs").defaultBlockState();
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) level.setBlock(floor.offset(x, 1, z), stone.defaultBlockState(), 2);
        for (Direction side : Direction.Plane.HORIZONTAL) level.setBlock(floor.above().relative(side), step.setValue(StairBlock.FACING, side.getOpposite()), 2);
        level.setBlock(floor.above(), rim.defaultBlockState(), 2);
        level.setBlock(floor.above(2), ModBlocks.OUTPOST_TOTEM.get().defaultBlockState(), 2);
    }

    /** A platform on posts, with a roof of planks and a ladder on the inner side. {@code x} and {@code z} point outside. */
    private static void tower(WorldGenLevel level, RandomSource random, BlockPos base, int x, int z, BlockState log, BlockState planks) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean corner = dx != 0 && dz != 0;
                for (int y = 0; corner && y < TOWER + 3; y++) level.setBlock(base.offset(dx, y, dz), log, 2);
                level.setBlock(base.offset(dx, TOWER - 1, dz), planks, 2);
                level.setBlock(base.offset(dx, TOWER + 3, dz), planks, 2);
                if (!corner && (dx != 0 || dz != 0) && !(dx == -x && dz == 0)) level.setBlock(base.offset(dx, TOWER, dz), ModBlocks.MAPLE.fence().get().defaultBlockState(), 2);
            }
        }
        Direction inner = x > 0 ? Direction.WEST : Direction.EAST;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos rail = base.above(TOWER).relative(side);
            if (level.getBlockState(rail).getBlock() instanceof FenceBlock) level.setBlock(rail, Block.updateFromNeighbourShapes(level.getBlockState(rail), level, rail), 2);
        }
        level.setBlock(base, log, 2);
        for (int y = 0; y < TOWER; y++) {
            if (y < TOWER - 1) level.setBlock(base.above(y), log, 2);
            level.setBlock(base.offset(-x, y, 0), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, inner), 2);
        }
        level.setBlock(base.above(TOWER + 2), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), 2);
    }

    /** Wool on the ground and above, open on one side, with a chest or a bed of hay. */
    private static void tent(WorldGenLevel level, RandomSource random, BlockPos middle, Block wool, Direction opening) {
        for (int along = -1; along <= 1; along++) {
            BlockPos row = middle.relative(opening, along);
            for (int side : new int[] {-1, 1}) {
                level.setBlock(row.relative(opening.getClockWise(), 2 * side), wool.defaultBlockState(), 2);
                level.setBlock(row.above().relative(opening.getClockWise(), side), wool.defaultBlockState(), 2);
            }
            level.setBlock(row.above(2), wool.defaultBlockState(), 2);
        }
        BlockPos back = middle.relative(opening, -1);
        level.setBlock(back, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, opening), 2);
        RandomizableContainerBlockEntity.setLootTable(level, random, back, CHEST);
        level.setBlock(back.relative(opening.getClockWise()), Blocks.HAY_BLOCK.defaultBlockState(), 2);
        level.setBlock(back.relative(opening.getCounterClockWise()), Blocks.BARREL.defaultBlockState(), 2);
    }
}
