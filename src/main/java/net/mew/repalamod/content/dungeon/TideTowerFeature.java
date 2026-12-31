package net.mew.repalamod.content.dungeon;

import com.mojang.serialization.Codec;

import net.mew.repalamod.content.compass.DungeonLog;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Tide Tower: a dry round tower standing on the sea floor. The only way in is the roof, just above the water; each
 * floor is guarded, and the safe waits at the very bottom.
 */
public class TideTowerFeature extends Feature<NoneFeatureConfiguration> {
    public static final ResourceLocation CHEST = RepalamodMod.id("chests/tide_tower");
    public static final int RADIUS = 6, FLOOR_HEIGHT = 5;
    private static final int FOUNDATION = 4, MIN_DEPTH = 12;

    public TideTowerFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos center = new BlockPos((context.origin().getX() & ~15) + 8, 0, (context.origin().getZ() & ~15) + 8);
        int bottom = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, center.getX(), center.getZ());
        int depth = level.getSeaLevel() - bottom;
        if (depth < MIN_DEPTH) return false;
        // The roof ends 2 to 6 blocks above the water.
        int floors = (depth + 2 + FLOOR_HEIGHT - 1) / FLOOR_HEIGHT;
        build(level, context.random(), center.atY(bottom), floors, level.getSeaLevel());
        DungeonLog.note(level, center.atY(bottom));
        return true;
    }

    /** {@code base} is the middle of the lowest floor. Ladders are on the north and south walls in turn. */
    public static void build(WorldGenLevel level, RandomSource random, BlockPos base, int floors, int seaLevel) {
        int roof = floors * FLOOR_HEIGHT;
        for (int x = -RADIUS - 1; x <= RADIUS + 1; x++) {
            for (int z = -RADIUS - 1; z <= RADIUS + 1; z++) {
                int distance = x * x + z * z;
                if (distance > (RADIUS + 1) * (RADIUS + 1)) continue;
                boolean wall = distance > RADIUS * RADIUS;
                for (int y = -FOUNDATION; y <= roof + 4; y++) {
                    boolean parapet = wall && y == roof + 1;
                    boolean solid = y <= 0 || y <= roof && (wall || y % FLOOR_HEIGHT == 0) || parapet;
                    BlockState state = !solid ? Blocks.AIR.defaultBlockState() : wall ? wall(random, y) : Blocks.DARK_PRISMARINE.defaultBlockState();
                    level.setBlock(base.offset(x, y, z), state, 2);
                }
            }
        }

        for (int floor = 0; floor < floors; floor++) {
            BlockPos middle = base.above(floor * FLOOR_HEIGHT + 1);
            Direction side = ladderSide(floor);
            BlockPos ladder = middle.relative(side, RADIUS);
            for (int y = 0; y < FLOOR_HEIGHT; y++) level.setBlock(ladder.above(y), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, side.getOpposite()), 2);
            for (int x : new int[] {-RADIUS, RADIUS}) level.setBlock(middle.offset(x, 3, 0), Blocks.SEA_LANTERN.defaultBlockState(), 2);
            if (floor == 0) {
                level.setBlock(middle, ModBlocks.VAULT.get().defaultBlockState().setValue(VaultBlock.FACING, side), 2);
                continue;
            }
            level.setBlock(middle, Blocks.SPAWNER.defaultBlockState(), 2);
            if (level.getBlockEntity(middle) instanceof SpawnerBlockEntity spawner) spawner.setEntityId(random.nextInt(3) == 0 ? EntityType.SKELETON : EntityType.DROWNED, random);
            BlockPos chest = middle.east(RADIUS);
            level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST), 2);
            RandomizableContainerBlockEntity.setLootTable(level, random, chest, CHEST);
        }

        // Outside, from just under the water up to the roof, through a gap in the parapet.
        BlockPos outside = base.west(RADIUS + 2);
        for (int y = Math.max(1, seaLevel - 3 - base.getY()); y <= roof; y++) {
            level.setBlock(outside.above(y), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST)
                    .setValue(LadderBlock.WATERLOGGED, base.getY() + y < seaLevel), 2);
        }
        level.setBlock(base.west(RADIUS + 1).above(roof + 1), Blocks.AIR.defaultBlockState(), 2);
    }

    public static Direction ladderSide(int floor) {
        return floor % 2 == 0 ? Direction.NORTH : Direction.SOUTH;
    }

    private static BlockState wall(RandomSource random, int y) {
        if (y > 0 && y % FLOOR_HEIGHT == 0) return Blocks.DARK_PRISMARINE.defaultBlockState();
        return (random.nextInt(4) == 0 ? Blocks.PRISMARINE : Blocks.PRISMARINE_BRICKS).defaultBlockState();
    }
}
