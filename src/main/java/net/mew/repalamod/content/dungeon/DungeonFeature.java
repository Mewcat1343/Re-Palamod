package net.mew.repalamod.content.dungeon;

import net.mew.repalamod.content.expedition.ExpeditionRun;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.profile.Profiles;
import com.mojang.serialization.Codec;

import net.mew.repalamod.content.compass.DungeonLog;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.expedition.Hall;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.common.Tags;

/**
 * Puts the hall of a dungeon on the surface of the overworld or on the ground of the Nether. The biome decides whose dungeon it is; the
 * larger the hall, the harder what waits in it.
 */
public class DungeonFeature extends Feature<NoneFeatureConfiguration> {
    private static final int MAX_SLOPE = 6, NETHER_LAVA = 32, NETHER_ROOF = 110;
    /** Out of 100, from small to gigantic. */
    private static final int[] CHANCES = {50, 30, 15, 5};

    public DungeonFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    public static ResourceLocation chest(BossKind kind) {
        return RepalamodMod.id("chests/sanctuary/" + kind.id());
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!Profiles.server().is(Toggle.EXPEDITIONS)) return false;
        WorldGenLevel level = context.level();
        int size = Profiles.server().is(Toggle.GRADUAL_DUNGEONS) ? size(context.random()) : ExpeditionRun.PLAIN;
        BlockPos center = new BlockPos((context.origin().getX() & ~15) + 8, 0, (context.origin().getZ() & ~15) + 8);
        int radius = new Hall(center, BossKind.NIMBRIA, size).reach();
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
        new Hall(floor, kindOf(level.getBiome(floor), context.random()), size).build(level);
        DungeonLog.note(level, floor);
        return true;
    }

    /** Around a pedestal set in creative mode. */
    public static void raise(ServerLevel level, BlockPos floor, RandomSource random) {
        new Hall(floor, kindOf(level.getBiome(floor), random), size(random)).build(level);
        DungeonLog.note(level, floor);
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
}
