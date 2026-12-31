package net.mew.repalamod.content.corruption;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.travel.GateWorld;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.DecorBlocks;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.worldgen.AddedLevels;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;

import java.util.stream.Stream;

/**
 * A land where it is always night, with the relief of the overworld under another seed: purple soil, ruins, corrupted
 * monsters, and an air that slowly corrupts those who breathe it.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class CorruptedLand {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, RepalamodMod.id("corrupted_land"));
    private static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, RepalamodMod.id("corrupted_land"));
    private static final ResourceKey<DimensionType> TYPE = ResourceKey.create(Registries.DIMENSION_TYPE, RepalamodMod.id("corrupted_land"));
    private static final long SALT = 0x434F5252555054L;
    private static final int SEA = 48;

    @Nullable
    private static GateWorld gate;

    private CorruptedLand() {}

    public static boolean is(Level level) {
        return level.dimension() == KEY;
    }

    /** Built at the first use, once the blocks exist. */
    public static GateWorld gate() {
        if (gate == null) {
            gate = new GateWorld(KEY, "repalamodCorruptedBack", Toggle.CORRUPTED_LAND, ModBlocks.CORRUPTED_GATE, DecorBlocks.get("chaos_metal").defaultBlockState(), DecorBlocks.get("chaos_metal_block").defaultBlockState(),
                    Blocks.SOUL_LANTERN.defaultBlockState(), "corruption.repalamod.welcome");
        }
        return gate;
    }

    private static final class Generator extends NoiseBasedChunkGenerator {
        private Generator(BiomeSource biomes, Holder<NoiseGeneratorSettings> settings) {
            super(biomes, settings);
        }

        @Override
        public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> structures, RandomState random, long seed) {
            return ChunkGeneratorStructureState.createForFlat(random, seed, getBiomeSource(), Stream.empty());
        }
    }

    private static SurfaceRules.RuleSource block(BlockState state) {
        return SurfaceRules.state(state);
    }

    private static NoiseGeneratorSettings settings(NoiseGeneratorSettings land) {
        SurfaceRules.RuleSource soil = block(ModBlocks.CORRUPTED_SOIL.get().defaultBlockState()), scum = block(DecorBlocks.get("chaos_scum").defaultBlockState());
        SurfaceRules.RuleSource surface = SurfaceRules.sequence(
                SurfaceRules.ifTrue(SurfaceRules.verticalGradient("bedrock_floor", VerticalAnchor.bottom(), VerticalAnchor.aboveBottom(5)), block(Blocks.BEDROCK.defaultBlockState())),
                SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(), SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, SurfaceRules.sequence(SurfaceRules.ifTrue(SurfaceRules.waterBlockCheck(0, 0), soil), scum)),
                        SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, scum))));
        return new NoiseGeneratorSettings(land.noiseSettings(), ModBlocks.CORRUPTED_STONE.get().defaultBlockState(), ModBlocks.SULFURIC_WATER.get().defaultBlockState(), land.noiseRouter(), surface,
                land.spawnTarget(), SEA, false, true, false, false);
    }

    @SubscribeEvent
    public static void onStarting(ServerStartingEvent event) {
        MinecraftServer server = event.getServer();
        if (server.getLevel(KEY) != null) return;
        RegistryAccess registries = server.registryAccess();
        NoiseGeneratorSettings land = registries.registryOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
        BiomeSource biomes = new FixedBiomeSource(registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(BIOME));
        LevelStem stem = new LevelStem(registries.registryOrThrow(Registries.DIMENSION_TYPE).getHolderOrThrow(TYPE), new Generator(biomes, Holder.direct(settings(land))));
        AddedLevels.add(server, KEY, stem, SALT);
    }
}
