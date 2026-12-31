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
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Forgotten Vault: a round central hall with the safe, and four wings ending in a guarded room. Built around the
 * middle of the chunk and never further than {@link #REACH} blocks, which stays inside the area a feature may write to.
 */
public class ForgottenVaultFeature extends Feature<NoneFeatureConfiguration> {
    public static final ResourceLocation CHEST = RepalamodMod.id("chests/forgotten_vault");
    private static final int HALL = 6, ROOM = 3, ROOM_DISTANCE = 11, HEIGHT = 5;
    public static final int REACH = ROOM_DISTANCE + ROOM + 1;

    public ForgottenVaultFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        BlockPos center = new BlockPos((origin.getX() & ~15) + 8, origin.getY(), (origin.getZ() & ~15) + 8);
        if (center.getY() - 2 <= level.getMinBuildHeight() || !buried(level, center)) return false;

        hall(level, random, center);
        for (Direction side : Direction.Plane.HORIZONTAL) wing(level, random, center, side);
        level.setBlock(center, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
        level.setBlock(center.above(), ModBlocks.VAULT.get().defaultBlockState().setValue(VaultBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random)), 2);
        DungeonLog.note(level, center);
        return true;
    }

    /** Solid ground at the four ends and above: a vault never sticks out of a hill or hangs in a large cave. */
    private static boolean buried(WorldGenLevel level, BlockPos center) {
        if (!solid(level, center.above(HEIGHT + 2))) return false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (!solid(level, center.relative(side, REACH)) || !solid(level, center.relative(side, REACH).above(HEIGHT))) return false;
        }
        return true;
    }

    private static boolean solid(WorldGenLevel level, BlockPos pos) {
        return level.getBlockState(pos).isSolidRender(level, pos);
    }

    private static void hall(WorldGenLevel level, RandomSource random, BlockPos center) {
        int outer = (HALL + 1) * (HALL + 1);
        for (int x = -HALL - 1; x <= HALL + 1; x++) {
            for (int z = -HALL - 1; z <= HALL + 1; z++) {
                int distance = x * x + z * z;
                if (distance > outer) continue;
                boolean wall = distance > HALL * HALL;
                for (int y = -1; y <= HEIGHT + 1; y++) {
                    BlockPos pos = center.offset(x, y, z);
                    if (wall || y == HEIGHT + 1) level.setBlock(pos, brick(random), 2);
                    else if (y == -1) level.setBlock(pos, (distance / 9 % 2 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES).defaultBlockState(), 2);
                    else level.setBlock(pos, Blocks.CAVE_AIR.defaultBlockState(), 2);
                }
            }
        }
        for (int x : new int[] {-3, 3}) {
            for (int z : new int[] {-3, 3}) {
                for (int y = 0; y <= HEIGHT; y++) level.setBlock(center.offset(x, y, z), Blocks.POLISHED_BASALT.defaultBlockState(), 2);
            }
        }
        lantern(level, center.above(HEIGHT));
    }

    private static void wing(WorldGenLevel level, RandomSource random, BlockPos center, Direction side) {
        BlockPos room = center.relative(side, ROOM_DISTANCE);
        for (int x = -ROOM - 1; x <= ROOM + 1; x++) {
            for (int z = -ROOM - 1; z <= ROOM + 1; z++) {
                boolean wall = Math.abs(x) > ROOM || Math.abs(z) > ROOM;
                for (int y = -1; y <= HEIGHT - 1; y++) {
                    boolean shell = wall || y == -1 || y == HEIGHT - 1;
                    level.setBlock(room.offset(x, y, z), shell ? brick(random) : Blocks.CAVE_AIR.defaultBlockState(), 2);
                }
            }
        }
        // The passage goes through the wall of the hall and the wall of the room.
        Direction across = side.getClockWise();
        for (int step = HALL - 1; step <= ROOM_DISTANCE - ROOM; step++) {
            for (int width = -1; width <= 1; width++) {
                BlockPos floor = center.relative(side, step).relative(across, width);
                level.setBlock(floor.below(), brick(random), 2);
                for (int y = 0; y < 3; y++) level.setBlock(floor.above(y), Blocks.CAVE_AIR.defaultBlockState(), 2);
            }
        }

        level.setBlock(room, Blocks.SPAWNER.defaultBlockState(), 2);
        if (level.getBlockEntity(room) instanceof SpawnerBlockEntity spawner) spawner.setEntityId(guard(random), random);
        BlockPos chest = room.relative(side, ROOM);
        level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, side.getOpposite()), 2);
        RandomizableContainerBlockEntity.setLootTable(level, random, chest, CHEST);
        lantern(level, room.above(HEIGHT - 2));
    }

    private static void lantern(WorldGenLevel level, BlockPos pos) {
        level.setBlock(pos, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), 2);
    }

    private static EntityType<?> guard(RandomSource random) {
        return switch (random.nextInt(4)) {
            case 0 -> EntityType.SKELETON;
            case 1 -> EntityType.SPIDER;
            case 2 -> EntityType.HUSK;
            default -> EntityType.ZOMBIE;
        };
    }

    private static BlockState brick(RandomSource random) {
        float roll = random.nextFloat();
        return (roll < 0.70F ? Blocks.DEEPSLATE_BRICKS : roll < 0.92F ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.CHISELED_DEEPSLATE).defaultBlockState();
    }
}
