package net.mew.repalamod.content.corruption;

import com.mojang.serialization.Codec;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.DecorBlocks;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** What stands on the corrupted soil: thorns and dead trees everywhere, now and then a ruined tower. */
public class CorruptedFeature extends Feature<NoneFeatureConfiguration> {
    public static final ResourceLocation CHEST = RepalamodMod.id("chests/corrupted_ruin");
    private static final int HALF = 4;

    private final boolean ruin;

    public CorruptedFeature(Codec<NoneFeatureConfiguration> codec, boolean ruin) {
        super(codec);
        this.ruin = ruin;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos at = context.origin();
        if (!level.getBlockState(at.below()).is(ModBlocks.CORRUPTED_SOIL.get()) || !level.isEmptyBlock(at)) return false;
        RandomSource random = context.random();
        if (ruin) return ruin(level, at, random);
        if (random.nextInt(3) == 0) thorn(level, at, random);
        else tree(level, at, random);
        return true;
    }

    /** A leaning spike of stone, its tip corrupted through. */
    private void thorn(WorldGenLevel level, BlockPos at, RandomSource random) {
        int height = 4 + random.nextInt(8);
        Direction lean = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos.MutableBlockPos pos = at.mutable().move(0, -2, 0);
        for (int y = 0; y < height + 2; y++) {
            double radius = 1.9 * (height + 2 - y) / (height + 2);
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                if (x * x + z * z > radius * radius) continue;
                BlockPos part = pos.offset(x, 0, z);
                if (y > 1 && !level.isEmptyBlock(part)) continue;
                level.setBlock(part, (y > height - 2 || random.nextInt(14) == 0 ? ModBlocks.CORRUPTED_BLOCK : ModBlocks.CORRUPTED_STONE).get().defaultBlockState(), 2);
            }
            pos.move(Direction.UP);
            if (y > 2 && random.nextInt(3) == 0) pos.move(lean);
        }
    }

    private void tree(WorldGenLevel level, BlockPos at, RandomSource random) {
        BlockState log = ModBlocks.DEAD.log().get().defaultBlockState();
        int height = 4 + random.nextInt(4);
        for (int y = 0; y < height; y++) if (level.isEmptyBlock(at.above(y))) level.setBlock(at.above(y), log, 2);
        for (Direction towards : Direction.Plane.HORIZONTAL) {
            Direction side = towards;
            if (random.nextInt(4) == 0) continue;
            BlockPos.MutableBlockPos pos = at.above(1 + random.nextInt(height - 2)).mutable();
            int length = 1 + random.nextInt(3);
            for (int i = 0; i < length; i++) {
                pos.move(side);
                if (level.isEmptyBlock(pos)) level.setBlock(pos, log.setValue(RotatedPillarBlock.AXIS, side.getAxis()), 2);
                // the branches climb and turn, else the trees look like crosses
                pos.move(Direction.UP);
                if (level.isEmptyBlock(pos)) level.setBlock(pos, log, 2);
                if (random.nextInt(3) == 0) side = random.nextBoolean() ? side.getClockWise() : side.getCounterClockWise();
            }
        }
        if (random.nextInt(3) == 0) level.setBlock(at.above(height), ModBlocks.CORRUPTED_BLOCK.get().defaultBlockState(), 2);
    }

    /** A round tower open to the sky, with a spawner over the chest. */
    private boolean ruin(WorldGenLevel level, BlockPos at, RandomSource random) {
        int lowest = at.getY(), highest = at.getY();
        for (int x = -HALF; x <= HALF; x += HALF) for (int z = -HALF; z <= HALF; z += HALF) {
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, at.getX() + x, at.getZ() + z);
            lowest = Math.min(lowest, y);
            highest = Math.max(highest, y);
        }
        if (highest - lowest > 5) return false;
        build(level, at.atY((lowest + highest) / 2), random);
        return true;
    }

    /** {@code at} is the first empty block over the middle of the floor. */
    public static void build(WorldGenLevel level, BlockPos at, RandomSource random) {
        Block[] wall = {DecorBlocks.get("chaos_metal_scrap"), DecorBlocks.get("chaos_metal_scrap"), DecorBlocks.get("dirty_chaos_metal"), DecorBlocks.get("chaos_metal")};
        BlockState air = Blocks.AIR.defaultBlockState();
        int height = 7 + random.nextInt(4);
        for (int x = -HALF; x <= HALF; x++) for (int z = -HALF; z <= HALF; z++) {
            double distance = Math.sqrt(x * x + z * z);
            if (distance > HALF + 0.4) continue;
            boolean edge = distance > HALF - 0.7;
            for (int y = -5; y < 0; y++) if (y == -1 || !level.getBlockState(at.offset(x, y, z)).isSolidRender(level, at.offset(x, y, z))) level.setBlock(at.offset(x, y, z), (y == -1 && !edge ? distance < 1.5 ? DecorBlocks.get("chaos_metal_block") : DecorBlocks.get("chaos_scum") : DecorBlocks.get("chaos_metal_scrap")).defaultBlockState(), 2);
            boolean door = Math.min(Math.abs(x), Math.abs(z)) == 0 && z < 0;
            int top = edge ? height - random.nextInt(4) - (x + z > 0 ? 0 : 2) : 0;
            for (int y = 0; y <= height; y++) {
                boolean window = y == 4 && Math.min(Math.abs(x), Math.abs(z)) == 0;
                level.setBlock(at.offset(x, y, z), y < top && !(door && y < 3) && !window ? wall[random.nextInt(wall.length)].defaultBlockState() : air, 2);
            }
        }
        for (int x : new int[] {-2, 2}) for (int z : new int[] {-2, 2}) {
            level.setBlock(at.offset(x, 0, z), DecorBlocks.get("chaos_tank").defaultBlockState(), 2);
            if (random.nextBoolean()) level.setBlock(at.offset(x, 1, z), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
        }
        level.setBlock(at.offset(0, 0, 2), Blocks.CHEST.defaultBlockState(), 2);
        RandomizableContainerBlockEntity.setLootTable(level, random, at.offset(0, 0, 2), CHEST);
        level.setBlock(at, Blocks.SPAWNER.defaultBlockState(), 2);
        if (level.getBlockEntity(at) instanceof SpawnerBlockEntity spawner) spawner.setEntityId((random.nextBoolean() ? ModEntities.CORRUPTED_ZOMBIE : ModEntities.CORRUPTED_SKELETON).get(), random);
    }
}
