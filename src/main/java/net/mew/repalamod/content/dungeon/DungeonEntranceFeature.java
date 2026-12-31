package net.mew.repalamod.content.dungeon;

import net.mew.repalamod.content.expedition.ExpeditionGateBlock;
import net.mew.repalamod.content.expedition.ExpeditionRun;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.content.decor.FacingBlock;
import com.mojang.serialization.Codec;

import net.mew.repalamod.content.compass.DungeonLog;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.registry.DecorBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.common.Tags;

/**
 * The entrance of a dungeon, on the surface of the overworld or on the ground of the Nether: a paved place open to the sky, pillars, basins and, on its
 * steps, the great gate. The biome decides whose dungeon it is; the larger the place, the larger the dungeon behind.
 */
public class DungeonEntranceFeature extends Feature<NoneFeatureConfiguration> {
    private static final int FOUNDATION = 8, MAX_SLOPE = 6, NETHER_LAVA = 32, NETHER_ROOF = 110;
    /** Out of 100, from small to gigantic. */
    private static final int[] CHANCES = {50, 30, 15, 5};

    private record Theme(Block floor, Block worn, Block ring, Block pillar, Block cap, Block light, Block basin, Block stairs, Block veil, Block jar) {
        private static Theme of(String floor, String worn, String ring, String pillar, String cap, Block light, Block basin, String stairs, Block veil, String jar) {
            return new Theme(DecorBlocks.get(floor), DecorBlocks.get(worn), DecorBlocks.get(ring), DecorBlocks.get(pillar), DecorBlocks.get(cap), light, basin, DecorBlocks.get(stairs), veil, DecorBlocks.get(jar));
        }

        private static Theme of(BossKind kind) {
            return switch (kind) {
                case MANELIOS -> of("sea_stone_bricks", "mossy_sea_stone_bricks", "polished_sea_stone", "polished_gold_masonry", "gilded_sea_stone", Blocks.SEA_LANTERN, Blocks.WATER, "sea_stone_bricks_stairs", Blocks.LIGHT_BLUE_STAINED_GLASS, "jar_special");
                case NIMBRIA -> of("large_frost_stone_bricks", "cracked_large_frost_stone_bricks", "dark_frost_tiles", "chiseled_frost_stone", "orange_dark_frost_tiles", DecorBlocks.get("orange_crystal_lamp"), Blocks.LAVA, "frost_stone_bricks_stairs", Blocks.PURPLE_STAINED_GLASS, "jar_dwarven");
                case TALIKUS -> of("talikus_mossy_jungle_rock_bricks", "talikus_partially_mossy_dirt", "talikus_jungle_rock_bricks", "talikus_mossy_log", "talikus_mossy_leaves_1", DecorBlocks.get("talikus_bioluminescent_fruit"), Blocks.MOSS_BLOCK, "talikus_jungle_rock_bricks_stairs", Blocks.LIME_STAINED_GLASS, "dungeon_jar");
                case VITALYS, VORAGOS -> of("vitalys_red_tiles", "vitalys_soil", "vitalys_red_bricks", "vitalys_blue_bricks", "vitalys_mixed_tile_1", Blocks.SHROOMLIGHT, Blocks.LAVA, "vitalys_red_bricks_stairs", Blocks.ORANGE_STAINED_GLASS, "dungeon_jar");
            };
        }
    }

    public DungeonEntranceFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    public static ResourceLocation chest(BossKind kind) {
        return RepalamodMod.id("chests/sanctuary/" + kind.id());
    }

    /** From the middle to the edge, for a size from 1 to 4. Never more than 22: the land around is not there yet. */
    public static int radius(int size) {
        return 5 + 4 * size;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!Profiles.server().is(Toggle.EXPEDITIONS)) return false;
        WorldGenLevel level = context.level();
        int size = Profiles.server().is(Toggle.GRADUAL_DUNGEONS) ? size(context.random()) : ExpeditionRun.PLAIN, radius = radius(size);
        BlockPos center = new BlockPos((context.origin().getX() & ~15) + 8, 0, (context.origin().getZ() & ~15) + 8);
        boolean nether = level.dimensionType().hasCeiling();
        int ground = nether ? cave(level, center) : level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, center.getX(), center.getZ()) - 1, lowest = ground, highest = ground;
        if (nether && ground < 0) return false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos edge = center.relative(side, radius);
            int height = nether ? near(level, edge.atY(ground)) : level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, edge.getX(), edge.getZ()) - 1;
            // never on another one
            if (level.getBlockState(edge.atY(height)).getBlock().getDescriptionId().startsWith("block." + RepalamodMod.MODID)) return false;
            lowest = Math.min(lowest, height);
            highest = Math.max(highest, height);
        }
        if (highest - lowest > MAX_SLOPE + size || lowest < (nether ? NETHER_LAVA - 2 : level.getSeaLevel() - 1)) return false;
        BlockPos floor = center.atY((lowest + highest) / 2);
        build(level, context.random(), floor, kindOf(level.getBiome(floor), context.random()), size);
        DungeonLog.note(level, floor);
        return true;
    }

    private static int size(RandomSource random) {
        double larger = Profiles.server().get(Rate.LARGE_DUNGEONS), all = CHANCES[0];
        for (int i = 1; i < CHANCES.length; i++) all += CHANCES[i] * larger;
        double roll = random.nextDouble() * all - CHANCES[0];
        int size = 1;
        while (roll >= 0 && size < CHANCES.length) roll -= CHANCES[size++] * larger;
        return size;
    }

    /** The highest ground under a large hollow of the Nether, -1 when there is none. */
    private static int cave(WorldGenLevel level, BlockPos column) {
        int air = 0;
        for (int y = NETHER_ROOF; y >= NETHER_LAVA; y--) {
            BlockState state = level.getBlockState(column.atY(y));
            if (state.isAir()) air++;
            else if (air >= 14 && state.getFluidState().isEmpty()) return y;
            else air = 0;
        }
        return -1;
    }

    /** The ground beside {@code pos}, or far below when there is only a hole. */
    private static int near(WorldGenLevel level, BlockPos pos) {
        for (int y = 8; y >= -8; y--) {
            BlockState state = level.getBlockState(pos.above(y));
            if (!state.isAir() && level.getBlockState(pos.above(y + 1)).isAir()) return state.getFluidState().isEmpty() ? pos.getY() + y : -64;
        }
        return level.getBlockState(pos).isAir() ? -64 : pos.getY();
    }

    private static BossKind kindOf(Holder<Biome> biome, RandomSource random) {
        if (biome.is(Biomes.CRIMSON_FOREST) || biome.is(Biomes.NETHER_WASTES)) return BossKind.VITALYS;
        if (biome.is(Biomes.WARPED_FOREST)) return BossKind.TALIKUS;
        if (biome.is(Biomes.BASALT_DELTAS)) return BossKind.NIMBRIA;
        if (biome.is(Biomes.SOUL_SAND_VALLEY)) return BossKind.MANELIOS;
        if (biome.is(BiomeTags.IS_BEACH) || biome.is(Tags.Biomes.IS_SWAMP)) return BossKind.MANELIOS;
        if (biome.is(Tags.Biomes.IS_HOT_OVERWORLD) && biome.is(Tags.Biomes.IS_DRY_OVERWORLD) || biome.is(BiomeTags.IS_BADLANDS)) return BossKind.VITALYS;
        if (biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(Tags.Biomes.IS_COLD_OVERWORLD)) return BossKind.NIMBRIA;
        if (biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_JUNGLE)) return BossKind.TALIKUS;
        return BossKind.GUARDIANS.get(random.nextInt(BossKind.GUARDIANS.size()));
    }

    /** {@code floor} is the middle block of the ground of the place. */
    public static void build(WorldGenLevel level, RandomSource random, BlockPos floor, BossKind kind, int size) {
        Theme theme = Theme.of(kind);
        int radius = radius(size), steps = size - 1, cleared = 9 + 2 * size;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int distance = x * x + z * z;
                if (distance > radius * radius + radius) continue;
                boolean edge = distance > (radius - 1) * (radius - 1) + radius;
                for (int y = 1; y <= cleared; y++) set(level, floor.offset(x, y, z), Blocks.AIR);
                boolean ring = edge || Math.abs(Math.sqrt(distance) - radius * 0.55D) < 0.5D;
                set(level, floor.offset(x, 0, z), ring ? theme.ring : random.nextInt(3) == 0 ? theme.worn : theme.floor);
                for (int y = 1; y <= FOUNDATION; y++) {
                    BlockPos under = floor.offset(x, -y, z);
                    if (y > 1 && level.getBlockState(under).isSolidRender(level, under)) break;
                    set(level, under, theme.ring);
                }
                // a broken low wall, open on the four sides
                if (edge && Math.min(Math.abs(x), Math.abs(z)) > 2 && random.nextInt(5) > 0) set(level, floor.offset(x, 1, z), theme.ring);
            }
        }
        for (int i = 0; i < 4 + 4 * Math.min(size, 3); i++) {
            double angle = Math.PI * (2 * i + 1) / (4 + 4 * Math.min(size, 3));
            pillar(level, random, floor.offset((int) Math.round(Math.cos(angle) * (radius - 3)), 1, (int) Math.round(Math.sin(angle) * (radius - 3))), theme, 4 + size);
        }
        int far = steps + 6;
        if (size > 1) for (int x : new int[] {-1, 1}) for (int z : new int[] {-1, 1}) basin(level, floor.offset(x * far * 3 / 4, 0, z * far * 3 / 4), theme);
        steps(level, floor, theme, steps);
        gate(level, floor.above(steps), theme, kind, size);
        for (Direction side : size < 3 ? new Direction[] {Direction.EAST, Direction.WEST} : new Direction[] {Direction.EAST, Direction.WEST, Direction.NORTH, Direction.SOUTH}) {
            BlockPos chest = floor.above().relative(side, radius - 2).relative(side.getClockWise(), side.getAxis() == Direction.Axis.Z ? 3 : 0);
            level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, side.getOpposite()), 2);
            RandomizableContainerBlockEntity.setLootTable(level, random, chest, chest(kind));
        }
        for (int i = 0; i < 4 * size; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            BlockPos place = floor.offset((int) Math.round(Math.cos(angle) * (radius - 1.6D)), 1, (int) Math.round(Math.sin(angle) * (radius - 1.6D)));
            if (level.getBlockState(place).isAir()) level.setBlock(place, theme.jar.defaultBlockState().setValue(JarBlock.SHAPE, 1 + random.nextInt(6)), 2);
        }
    }

    /** Square terraces, with stairs in the middle of each side. */
    private static void steps(WorldGenLevel level, BlockPos floor, Theme theme, int steps) {
        for (int step = 1; step <= steps; step++) {
            int half = 3 + (steps - step);
            for (int x = -half; x <= half; x++) for (int z = -half; z <= half; z++) set(level, floor.offset(x, step, z), Math.max(Math.abs(x), Math.abs(z)) == half ? theme.ring : theme.floor);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int i = -1; i <= 1; i++) level.setBlock(floor.above(step).relative(side, half + 1).relative(side.getClockWise(), i), theme.stairs.defaultBlockState().setValue(StairBlock.FACING, side.getOpposite()), 2);
            }
        }
    }

    /** A frame as high as the dungeon is large, a veil of glass and the gate at its foot. */
    private static void gate(WorldGenLevel level, BlockPos ground, Theme theme, BossKind kind, int size) {
        int half = 1 + size / 2, height = 4 + size;
        for (int x = -half - 1; x <= half + 1; x++) {
            for (int y = 1; y <= height; y++) {
                boolean frame = Math.abs(x) == half + 1 || y == height, corner = Math.abs(x) == half + 1 && y == height;
                set(level, ground.offset(x, y, 0), corner ? theme.light : frame ? theme.pillar : theme.veil);
            }
        }
        for (int x = -half; x <= half; x++) set(level, ground.offset(x, height + 1, 0), x == 0 ? theme.light : theme.cap);
        level.setBlock(ground.above(), ExpeditionGateBlock.of(kind, size).setValue(FacingBlock.FACING, Direction.SOUTH), 2);
    }

    /** Some are broken; the others carry a light. */
    private static void pillar(WorldGenLevel level, RandomSource random, BlockPos base, Theme theme, int whole) {
        boolean broken = random.nextInt(3) == 0;
        int height = broken ? 2 + random.nextInt(2) : whole;
        for (int y = 0; y < height; y++) set(level, base.above(y), theme.pillar);
        if (broken) return;
        set(level, base.above(height), theme.light);
        set(level, base.above(height + 1), theme.cap);
        for (Direction side : Direction.Plane.HORIZONTAL) set(level, base.above(height - 1).relative(side), theme.cap);
    }

    /** Three by three, sunk in the floor, with a closed bottom so that nothing leaks out. */
    private static void basin(WorldGenLevel level, BlockPos middle, Theme theme) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-2, 0, -2), middle.offset(2, 0, 2))) {
            boolean inside = Math.abs(pos.getX() - middle.getX()) < 2 && Math.abs(pos.getZ() - middle.getZ()) < 2;
            set(level, pos, inside ? theme.basin : theme.ring);
            set(level, pos.below(), theme.ring);
        }
    }

    private static void set(WorldGenLevel level, BlockPos pos, Block block) {
        BlockState state = block.defaultBlockState();
        level.setBlock(pos, state.hasProperty(LeavesBlock.PERSISTENT) ? state.setValue(LeavesBlock.PERSISTENT, true) : state, 2);
    }
}
