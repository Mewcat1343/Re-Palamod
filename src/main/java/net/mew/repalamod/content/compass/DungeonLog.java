package net.mew.repalamod.content.compass;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Where the dungeons of a dimension stand, noted while the land is made: they are not structures the game could look up. */
public final class DungeonLog extends SavedData {
    private static final String NAME = "repalamod_dungeons", PLACES = "Places";
    private final Set<Long> places = new LinkedHashSet<>();

    public static DungeonLog of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(DungeonLog::load, DungeonLog::new, NAME);
    }

    /** Called by the threads that make the land. */
    public static void note(WorldGenLevel level, BlockPos pos) {
        ServerLevel server = level.getLevel();
        long place = pos.asLong();
        server.getServer().execute(() -> of(server).add(place));
    }

    void add(long place) {
        if (places.add(place)) setDirty();
    }

    /** The closest first, on the map: the depth does not count. */
    public List<BlockPos> closest(BlockPos from, int count) {
        return places.stream().map(BlockPos::of).sorted(Comparator.comparingDouble(pos -> flat(pos, from))).limit(count).toList();
    }

    private static double flat(BlockPos a, BlockPos b) {
        double x = a.getX() - b.getX(), z = a.getZ() - b.getZ();
        return x * x + z * z;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.put(PLACES, new LongArrayTag(List.copyOf(places)));
        return tag;
    }

    private static DungeonLog load(CompoundTag tag) {
        DungeonLog log = new DungeonLog();
        for (long place : tag.getLongArray(PLACES)) log.places.add(place);
        return log;
    }
}
