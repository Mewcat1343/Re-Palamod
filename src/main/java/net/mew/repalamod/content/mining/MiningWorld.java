package net.mew.repalamod.content.mining;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.travel.GateWorld;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.worldgen.AddedLevels;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.apache.commons.io.FileUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/**
 * A second land made for mining: like the overworld with another seed, without structures, and with richer ores. An
 * operator may ask for a new one, made at the next start.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class MiningWorld {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, RepalamodMod.id("mining"));
    private static final double RICHNESS = 1.5D;
    private static final long SALT = 0x4D494E494E47L;
    public static final GateWorld GATE = new GateWorld(KEY, "repalamodMiningBack", Toggle.MINING_WORLD, ModBlocks.MINING_GATE, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Blocks.DEEPSLATE_TILES.defaultBlockState(),
            Blocks.LANTERN.defaultBlockState(), "mining.repalamod.welcome");

    private MiningWorld() {}

    public static boolean is(Level level) {
        return level.dimension() == KEY;
    }

    /** What the rates of the profile are multiplied by in this land. The dungeons and the trees keep to the overworld. */
    public static double richness(ServerLevel level, Rate rate) {
        if (!is(level)) return 1.0D;
        return rate == Rate.DUNGEONS || rate == Rate.NATURAL_DUNGEONS ? 0.0D : rate.id().endsWith("_ore") ? RICHNESS * Profiles.server().get(Rate.MINING_WORLD) : 1.0D;
    }

    // --- The land ----------------------------------------------------------------------------------------------------

    /** Kept with the overworld: which land this is, and whether it is to be replaced. */
    private static final class State extends SavedData {
        private long number;
        private boolean replace;

        private static State of(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(State::load, State::new, "repalamod_mining");
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putLong("Number", number);
            tag.putBoolean("Replace", replace);
            return tag;
        }

        private static State load(CompoundTag tag) {
            State state = new State();
            state.number = tag.getLong("Number");
            state.replace = tag.getBoolean("Replace");
            return state;
        }
    }

    private static final class Generator extends NoiseBasedChunkGenerator {
        private Generator(BiomeSource biomes, Holder<NoiseGeneratorSettings> settings) {
            super(biomes, settings);
        }

        /** Nothing to find but ores. */
        @Override
        public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> structures, RandomState random, long seed) {
            return ChunkGeneratorStructureState.createForFlat(random, seed, getBiomeSource(), Stream.empty());
        }
    }

    @SubscribeEvent
    public static void onStarting(ServerStartingEvent event) {
        MinecraftServer server = event.getServer();
        if (server.getLevel(KEY) != null) return;
        State state = State.of(server);
        if (state.replace && forget(server)) {
            state.replace = false;
            state.number++;
            state.setDirty();
        }
        RegistryAccess registries = server.registryAccess();
        BiomeSource biomes = MultiNoiseBiomeSource.createFromPreset(registries.registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
        Holder<NoiseGeneratorSettings> settings = registries.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
        LevelStem stem = new LevelStem(registries.registryOrThrow(Registries.DIMENSION_TYPE).getHolderOrThrow(BuiltinDimensionTypes.OVERWORLD), new Generator(biomes, settings));
        AddedLevels.add(server, KEY, stem, SALT + state.number * 0x9E3779B97F4A7C15L);
    }

    /** Deletes the files of the old land, asked for by an operator. The level is not open yet. */
    private static boolean forget(MinecraftServer server) {
        Path folder = server.storageSource.getDimensionPath(KEY);
        if (!folder.endsWith(Path.of("dimensions", RepalamodMod.MODID, "mining"))) return false;
        try {
            if (Files.isDirectory(folder)) FileUtils.deleteDirectory(folder.toFile());
            RepalamodMod.LOGGER.info("The mining world was deleted, a new one is made");
            return true;
        } catch (IOException error) {
            RepalamodMod.LOGGER.error("The mining world could not be deleted", error);
            return false;
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("mining").requires(source -> source.hasPermission(4)).then(Commands.literal("reset").executes(context -> {
            context.getSource().sendSuccess(() -> Component.translatable("mining.repalamod.confirm").withStyle(ChatFormatting.GOLD), false);
            return 0;
        }).then(Commands.argument("confirm", StringArgumentType.word()).suggests((context, builder) -> builder.suggest("confirm").buildFuture()).executes(context -> {
            if (!StringArgumentType.getString(context, "confirm").equals("confirm")) return 0;
            State state = State.of(context.getSource().getServer());
            state.replace = true;
            state.setDirty();
            context.getSource().sendSuccess(() -> Component.translatable("mining.repalamod.reset").withStyle(ChatFormatting.GOLD), true);
            return 1;
        }))));
    }

    /** The land may have changed under the feet of a player who had left the game in it. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && is(player.level()) && !player.isSpectator() && !player.level().noCollision(player)) {
            Vec3 place = GateWorld.surface(player.serverLevel(), player.blockPosition());
            player.teleportTo(place.x, place.y, place.z);
        }
    }
}
