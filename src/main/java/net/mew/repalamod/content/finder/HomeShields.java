package net.mew.repalamod.content.finder;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The finders of a dimension that hide what is around them: a search does not load their land. */
final class HomeShields extends SavedData {
    private static final String NAME = "repalamod_home_shields", PLACES = "Places";
    private final Set<Long> places = new HashSet<>();

    static HomeShields of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(HomeShields::load, HomeShields::new, NAME);
    }

    void set(BlockPos pos, boolean on) {
        if (on ? places.add(pos.asLong()) : places.remove(pos.asLong())) setDirty();
    }

    boolean hides(BlockPos pos, int radius) {
        return places.stream().anyMatch(place -> pos.distSqr(BlockPos.of(place)) <= radius * radius);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.put(PLACES, new LongArrayTag(List.copyOf(places)));
        return tag;
    }

    private static HomeShields load(CompoundTag tag) {
        HomeShields shields = new HomeShields();
        for (long place : tag.getLongArray(PLACES)) shields.places.add(place);
        return shields;
    }
}
