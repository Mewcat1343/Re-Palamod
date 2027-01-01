package net.mew.repalamod.content.finder;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The protected home finders of a dimension, known even when their land is not loaded: nobody else settles or sleeps around them. */
public final class HomeShields extends SavedData {
    private static final String NAME = "repalamod_home_shields", SHIELDS = "Shields";

    /** {@code until}: the time of the world at which the last findium is burnt. */
    record Shield(UUID owner, List<String> allowed, int radius, long until) {}

    private final Map<BlockPos, Shield> shields = new HashMap<>();

    public static HomeShields of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(HomeShields::load, HomeShields::new, NAME);
    }

    void set(BlockPos pos, Shield shield) {
        if (!shield.equals(shields.put(pos.immutable(), shield))) setDirty();
    }

    void remove(BlockPos pos) {
        if (shields.remove(pos) != null) setDirty();
    }

    /** True for a player who may neither set a home nor rest where they stand. */
    public boolean refuses(Player player) {
        long now = player.level().getGameTime();
        String name = player.getGameProfile().getName();
        return shields.entrySet().stream().anyMatch(entry -> {
            Shield shield = entry.getValue();
            return shield.until > now && player.blockPosition().closerThan(entry.getKey(), shield.radius) && !shield.owner.equals(player.getUUID()) && shield.allowed.stream().noneMatch(name::equalsIgnoreCase);
        });
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        shields.forEach((pos, shield) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Pos", pos.asLong());
            entry.putUUID("Owner", shield.owner);
            entry.put("Allowed", names(shield.allowed));
            entry.putInt("Radius", shield.radius);
            entry.putLong("Until", shield.until);
            list.add(entry);
        });
        tag.put(SHIELDS, list);
        return tag;
    }

    private static HomeShields load(CompoundTag tag) {
        HomeShields shields = new HomeShields();
        for (Tag each : tag.getList(SHIELDS, Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) each;
            shields.shields.put(BlockPos.of(entry.getLong("Pos")), new Shield(entry.getUUID("Owner"), names(entry.getList("Allowed", Tag.TAG_STRING)), entry.getInt("Radius"), entry.getLong("Until")));
        }
        return shields;
    }

    static ListTag names(List<String> names) {
        ListTag list = new ListTag();
        names.forEach(name -> list.add(StringTag.valueOf(name)));
        return list;
    }

    static List<String> names(ListTag list) {
        List<String> names = new ArrayList<>();
        list.forEach(name -> names.add(name.getAsString()));
        return names;
    }
}
