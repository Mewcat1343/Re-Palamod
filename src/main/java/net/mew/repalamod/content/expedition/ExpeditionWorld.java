package net.mew.repalamod.content.expedition;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.worldgen.AddedLevels;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Optional;

/** The empty dimension where the rooms are built. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class ExpeditionWorld {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, RepalamodMod.id("expedition"));
    private static final ResourceKey<DimensionType> TYPE = ResourceKey.create(Registries.DIMENSION_TYPE, RepalamodMod.id("expedition"));

    private ExpeditionWorld() {}

    public static ServerLevel of(MinecraftServer server) {
        return server.getLevel(KEY);
    }

    public static boolean is(Level level) {
        return level.dimension() == KEY;
    }

    @SubscribeEvent
    public static void onStarting(ServerStartingEvent event) {
        MinecraftServer server = event.getServer();
        if (server.getLevel(KEY) != null) return;
        RegistryAccess registries = server.registryAccess();
        Holder<DimensionType> type = registries.registryOrThrow(Registries.DIMENSION_TYPE).getHolderOrThrow(TYPE);
        FlatLevelGeneratorSettings nothing = new FlatLevelGeneratorSettings(Optional.empty(), registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.THE_VOID), List.of());
        AddedLevels.add(server, KEY, new LevelStem(type, new FlatLevelSource(nothing)), 0);
    }
}
