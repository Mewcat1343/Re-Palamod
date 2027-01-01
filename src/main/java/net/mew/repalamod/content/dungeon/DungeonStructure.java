package net.mew.repalamod.content.dungeon;

import com.mojang.serialization.Codec;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.compass.DungeonLog;
import net.mew.repalamod.content.expedition.ExpeditionRun;
import net.mew.repalamod.content.expedition.Hall;
import net.mew.repalamod.content.expedition.Site;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.common.Tags;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.Optional;

/**
 * Puts a dungeon on the surface of the overworld or on the ground of the Nether. The biome decides whose dungeon it is; the larger the
 * hall of the pedestal, the harder what waits in it and the more halls behind it.
 */
public class DungeonStructure extends Structure {
    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, RepalamodMod.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, RepalamodMod.MODID);
    private static final Codec<DungeonStructure> CODEC = simpleCodec(DungeonStructure::new);
    private static final RegistryObject<StructureType<DungeonStructure>> TYPE = TYPES.register("dungeon", () -> () -> CODEC);
    private static final RegistryObject<StructurePieceType> PIECE = PIECES.register("dungeon", () -> (StructurePieceType.ContextlessType) Piece::new);

    private static final int MAX_SLOPE = 6, NETHER_LAVA = 32, NETHER_ROOF = 110;
    /** How far the ground of the other halls may be from the one of the first. */
    private static final int DEEPER = 9, HIGHER = 16;
    /** One place in so many keeps a dungeon, at the usual rate: about one for 600 chunks. */
    private static final double PLACES = 9.4D;
    /** Out of 100, from small to gigantic. */
    private static final int[] CHANCES = {50, 30, 15, 5};

    private DungeonStructure(StructureSettings settings) {
        super(settings);
    }

    public static ResourceLocation chest(BossKind kind) {
        return RepalamodMod.id("chests/sanctuary/" + kind.id());
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        RandomSource random = context.random();
        if (!Profiles.server().is(Toggle.EXPEDITIONS) || random.nextDouble() * PLACES >= Profiles.server().get(Rate.NATURAL_DUNGEONS)) return Optional.empty();
        int size = Profiles.server().is(Toggle.GRADUAL_DUNGEONS) ? size(random) : ExpeditionRun.PLAIN;
        BlockPos center = new BlockPos(context.chunkPos().getMiddleBlockX(), 0, context.chunkPos().getMiddleBlockZ());
        boolean nether = context.chunkGenerator().getSeaLevel() <= NETHER_LAVA;
        int radius = new Hall(center, BossKind.NIMBRIA, size).reach();
        int ground = nether ? cave(context, center) : height(context, center), lowest = ground, highest = ground;
        if (nether && ground < 0) return Optional.empty();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos edge = center.relative(side, radius);
            int height = nether ? near(context, edge, ground) : height(context, edge);
            lowest = Math.min(lowest, height);
            highest = Math.max(highest, height);
        }
        int sea = nether ? NETHER_LAVA - 2 : context.chunkGenerator().getSeaLevel() - 1;
        if (highest - lowest > MAX_SLOPE + size || lowest < sea) return Optional.empty();
        BlockPos floor = center.atY((lowest + highest) / 2);
        BossKind kind = kindOf(context.biomeSource().getNoiseBiome(QuartPos.fromBlock(floor.getX()), QuartPos.fromBlock(floor.getY()), QuartPos.fromBlock(floor.getZ()), context.randomState().sampler()), random);
        // fewer halls where the land does not carry them all
        for (int count = count(size, random); ; count--) {
            Site site = Site.of(floor, kind, size, count);
            if (count > 1 && !nether && !site.halls().stream().allMatch(hall -> carries(context, hall, floor.getY(), sea))) continue;
            int halls = count;
            return Optional.of(new GenerationStub(floor, builder -> {
                for (int i = 0; i < site.halls().size() + site.ways().size(); i++) builder.addPiece(new Piece(floor, kind, size, halls, i));
            }));
        }
    }

    private static boolean carries(GenerationContext context, Hall hall, int floor, int sea) {
        int ground = height(context, hall.floor());
        return ground >= sea && ground >= floor - DEEPER && ground <= floor + HIGHER;
    }

    private static int height(GenerationContext context, BlockPos pos) {
        return context.chunkGenerator().getFirstOccupiedHeight(pos.getX(), pos.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    /** Around a pedestal set in creative mode. */
    public static void raise(ServerLevel level, BlockPos floor, RandomSource random) {
        int size = size(random);
        Site.of(floor, kindOf(level.getBiome(floor), random), size, count(size, random)).build(level);
        DungeonLog.note(level, floor);
    }

    /** One or two halls for the small ones, up to five for the gigantic. */
    private static int count(int size, RandomSource random) {
        return Math.max(1, size - 1 + random.nextInt(3));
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
    private static int cave(GenerationContext context, BlockPos pos) {
        NoiseColumn column = context.chunkGenerator().getBaseColumn(pos.getX(), pos.getZ(), context.heightAccessor(), context.randomState());
        int air = 0;
        for (int y = NETHER_ROOF; y >= NETHER_LAVA; y--) {
            BlockState state = column.getBlock(y);
            if (state.isAir()) air++;
            else if (air >= 14 && state.getFluidState().isEmpty()) return y;
            else air = 0;
        }
        return -1;
    }

    /** The ground beside {@code ground}, or far below when there is only a hole. */
    private static int near(GenerationContext context, BlockPos pos, int ground) {
        NoiseColumn column = context.chunkGenerator().getBaseColumn(pos.getX(), pos.getZ(), context.heightAccessor(), context.randomState());
        for (int y = ground + 8; y >= ground - 8; y--) {
            BlockState state = column.getBlock(y);
            if (!state.isAir() && column.getBlock(y + 1).isAir()) return state.getFluidState().isEmpty() ? y : -64;
        }
        return column.getBlock(ground).isAir() ? -64 : ground;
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

    /** One hall, or one corridor: the numbers of the corridors follow those of the halls. */
    private static final class Piece extends StructurePiece {
        private final BlockPos floor;
        private final BossKind kind;
        private final int size, halls, index;

        private Piece(BlockPos floor, BossKind kind, int size, int halls, int index) {
            super(PIECE.get(), 0, box(Site.of(floor, kind, size, halls), index));
            this.floor = floor;
            this.kind = kind;
            this.size = size;
            this.halls = halls;
            this.index = index;
        }

        private Piece(CompoundTag tag) {
            super(PIECE.get(), tag);
            floor = BlockPos.of(tag.getLong("Floor"));
            kind = BossKind.valueOf(tag.getString("Kind"));
            size = tag.getInt("Size");
            halls = tag.getInt("Halls");
            index = tag.getInt("Index");
        }

        private static BoundingBox box(Site site, int index) {
            return index < site.halls().size() ? site.halls().get(index).around() : site.ways().get(index - site.halls().size()).box();
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putLong("Floor", floor.asLong());
            tag.putString("Kind", kind.name());
            tag.putInt("Size", size);
            tag.putInt("Halls", halls);
            tag.putInt("Index", index);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox area, ChunkPos chunk, BlockPos pos) {
            Site site = Site.of(floor, kind, size, halls);
            if (index < site.halls().size()) site.halls().get(index).build(level, area);
            else site.ways().get(index - site.halls().size()).build(level, area);
            if (index == 0 && area.isInside(floor)) DungeonLog.note(level, floor);
        }
    }
}
