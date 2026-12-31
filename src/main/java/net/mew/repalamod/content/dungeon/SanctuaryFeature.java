package net.mew.repalamod.content.dungeon;

import net.mew.repalamod.registry.ModBlocks;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.common.Tags;

/**
 * The sanctuary of a guardian: a round arena open to the sky, eight pillars, four basins and an altar in the middle to
 * call its guardian. The biome decides whose sanctuary it is. Two chests, a gate of expeditions, no monsters: the danger is the key.
 */
public class SanctuaryFeature extends Feature<NoneFeatureConfiguration> {
    public static final int RADIUS = 13;
    private static final int PILLARS = 10, BASINS = 7, CLEARED = 12, FOUNDATION = 8, MAX_SLOPE = 6;

    private record Theme(Block floor, Block worn, Block ring, Block pillar, Block cap, Block light, Block basin) {
        private static Theme of(String floor, String worn, String ring, String pillar, String cap, Block light, Block basin) {
            return new Theme(DecorBlocks.get(floor), DecorBlocks.get(worn), DecorBlocks.get(ring), DecorBlocks.get(pillar), DecorBlocks.get(cap), light, basin);
        }

        private static Theme of(BossKind kind) {
            return switch (kind) {
                case MANELIOS -> of("sea_stone_bricks", "mossy_sea_stone_bricks", "polished_sea_stone", "gilded_sea_stone", "gold_roof", Blocks.SEA_LANTERN, Blocks.WATER);
                case NIMBRIA -> of("frost_stone_bricks", "cracked_frost_stone_bricks", "dark_frost_tiles", "chiseled_frost_stone", "blue_dark_frost_tiles", DecorBlocks.get("blue_crystal_lamp"), Blocks.POWDER_SNOW);
                case TALIKUS -> of("bismuth_bricks", "bismuth_stone", "dark_bismuth_stone", "bismuth_column_2", "bismuth_panel", DecorBlocks.get("green_crystal_lamp"), Blocks.MOSS_BLOCK);
                case VITALYS, VORAGOS -> of("red_marble", "red_marble", "gilded_slate_bricks", "mayan_stone_7", "gilded_slate", DecorBlocks.get("orange_crystal_lamp"), Blocks.LAVA);
            };
        }
    }

    public SanctuaryFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    public static ResourceLocation chest(BossKind kind) {
        return RepalamodMod.id("chests/sanctuary/" + kind.id());
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos center = new BlockPos((context.origin().getX() & ~15) + 8, 0, (context.origin().getZ() & ~15) + 8);
        int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, center.getX(), center.getZ()) - 1, lowest = ground, highest = ground;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos edge = center.relative(side, RADIUS);
            int height = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, edge.getX(), edge.getZ()) - 1;
            lowest = Math.min(lowest, height);
            highest = Math.max(highest, height);
        }
        if (highest - lowest > MAX_SLOPE || lowest < level.getSeaLevel() - 1) return false;
        BlockPos floor = center.atY((lowest + highest) / 2);
        build(level, context.random(), floor, kindOf(level.getBiome(floor), context.random()));
        DungeonLog.note(level, floor);
        return true;
    }

    private static BossKind kindOf(Holder<Biome> biome, RandomSource random) {
        if (biome.is(BiomeTags.IS_BEACH) || biome.is(Tags.Biomes.IS_SWAMP)) return BossKind.MANELIOS;
        if (biome.is(Tags.Biomes.IS_HOT_OVERWORLD) && biome.is(Tags.Biomes.IS_DRY_OVERWORLD) || biome.is(BiomeTags.IS_BADLANDS)) return BossKind.VITALYS;
        if (biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(Tags.Biomes.IS_COLD_OVERWORLD)) return BossKind.NIMBRIA;
        if (biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_JUNGLE)) return BossKind.TALIKUS;
        return BossKind.GUARDIANS.get(random.nextInt(BossKind.GUARDIANS.size()));
    }

    /** {@code floor} is the middle block of the ground of the arena. */
    public static void build(WorldGenLevel level, RandomSource random, BlockPos floor, BossKind kind) {
        Theme theme = Theme.of(kind);
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                int distance = x * x + z * z;
                if (distance > RADIUS * RADIUS + RADIUS) continue;
                boolean edge = distance > (RADIUS - 1) * (RADIUS - 1) + RADIUS;
                for (int y = 1; y <= CLEARED; y++) set(level, floor.offset(x, y, z), Blocks.AIR);
                boolean ring = edge || distance / 12 == 4 || distance <= 6;
                set(level, floor.offset(x, 0, z), ring ? theme.ring : random.nextInt(3) == 0 ? theme.worn : theme.floor);
                for (int y = 1; y <= FOUNDATION; y++) {
                    BlockPos under = floor.offset(x, -y, z);
                    if (y > 1 && level.getBlockState(under).isSolidRender(level, under)) break;
                    set(level, under, theme.floor);
                }
                // a broken low wall, open on the four sides
                if (edge && Math.min(Math.abs(x), Math.abs(z)) > 2 && random.nextInt(5) > 0) set(level, floor.offset(x, 1, z), theme.ring);
            }
        }
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI / 8 + i * Math.PI / 4;
            pillar(level, random, floor.offset((int) Math.round(Math.cos(angle) * PILLARS), 1, (int) Math.round(Math.sin(angle) * PILLARS)), theme);
        }
        for (int x : new int[] {-1, 1}) for (int z : new int[] {-1, 1}) basin(level, floor.offset(x * (BASINS - 2), 0, z * (BASINS - 2)), theme);

        for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-1, 1, -1), floor.offset(1, 1, 1))) set(level, pos, theme.ring);
        set(level, floor.above(), theme.light);
        for (Direction side : new Direction[] {Direction.EAST, Direction.WEST}) {
            BlockPos chest = floor.above().relative(side, RADIUS - 3);
            level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, side.getOpposite()), 2);
            RandomizableContainerBlockEntity.setLootTable(level, random, chest, chest(kind));
        }
        if (Profiles.server().is(Toggle.EXPEDITIONS)) level.setBlock(floor.offset(0, 1, 3 - RADIUS), ModBlocks.EXPEDITION_GATE.get().defaultBlockState().setValue(FacingBlock.FACING, Direction.SOUTH), 2);
    }

    /** Some are broken; the others carry a light. */
    private static void pillar(WorldGenLevel level, RandomSource random, BlockPos base, Theme theme) {
        boolean broken = random.nextInt(3) == 0;
        int height = broken ? 2 + random.nextInt(2) : 6;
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
