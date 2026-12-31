package net.mew.repalamod.worldgen;

import com.google.common.collect.ImmutableList;
import net.minecraft.Util;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.border.BorderChangeListener;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.WorldData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;

/**
 * Dimensions added while the server starts instead of being data pack dimensions: one of those makes the game warn about
 * "experimental settings" at the creation of every world.
 */
public final class AddedLevels {
    private AddedLevels() {}

    /** {@code salt} makes the land different from the one of the overworld, 0 keeps its seed. */
    public static ServerLevel add(MinecraftServer server, ResourceKey<Level> key, LevelStem stem, long salt) {
        WorldData data = server.getWorldData();
        long seed = data.worldGenOptions().seed() ^ salt;
        ServerLevel level = new ServerLevel(server, Util.backgroundExecutor(), server.storageSource, new DerivedLevelData(data, data.overworldData()), key, stem,
                new LoggerChunkProgressListener(0), false, BiomeManager.obfuscateSeed(seed), ImmutableList.of(), false, server.overworld().getRandomSequences()) {
            @Override
            public long getSeed() {
                return seed;
            }
        };
        server.overworld().getWorldBorder().addListener(new BorderChangeListener.DelegateBorderChangeListener(level.getWorldBorder()));
        server.forgeGetWorldMap().put(key, level);
        server.markWorldsDirty();
        MinecraftForge.EVENT_BUS.post(new LevelEvent.Load(level));
        return level;
    }
}
