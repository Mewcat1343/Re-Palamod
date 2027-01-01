package net.mew.repalamod.content.travel;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.finder.HomeShields;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The homes of everyone, and where those who left the game sleep: a home finder looks for both, even when their owner is away. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Homes extends SavedData {
    private static final String FILE = "repalamod_homes", OLD = "repalamodHomes", NAME = "Name", HOMES = "Homes", REST = "Rest", LOST = "Lost";

    /** {@code home} is null for the place where the player left the game. */
    public record Found(UUID owner, String name, @Nullable String home, BlockPos pos) {}

    /** For each player: their name, their homes, where they rest. */
    private final Map<UUID, CompoundTag> players = new HashMap<>();

    public static Homes of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Homes::load, Homes::new, FILE);
    }

    private CompoundTag entry(Player player) {
        CompoundTag entry = players.computeIfAbsent(player.getUUID(), id -> new CompoundTag());
        entry.putString(NAME, player.getGameProfile().getName());
        // they were kept on the player before
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (kept.contains(OLD)) {
            CompoundTag old = kept.getCompound(OLD);
            old.merge(entry.getCompound(HOMES));
            entry.put(HOMES, old);
            kept.remove(OLD);
        }
        setDirty();
        return entry;
    }

    /** By name. What is changed here must be given back to {@link #set}. */
    CompoundTag get(ServerPlayer player) {
        return entry(player).getCompound(HOMES).copy();
    }

    public void set(ServerPlayer player, CompoundTag homes) {
        entry(player).put(HOMES, homes);
    }

    /** What lies within {@code radius} of a place, but what belongs to {@code except}. */
    public List<Found> around(ServerLevel level, BlockPos center, int radius, UUID except) {
        List<Found> found = new ArrayList<>();
        players.forEach((id, entry) -> {
            if (id.equals(except)) return;
            String name = entry.getString(NAME);
            CompoundTag homes = entry.getCompound(HOMES);
            for (String home : homes.getAllKeys()) {
                BlockPos pos = within(level, center, radius, homes.get(home));
                if (pos != null) found.add(new Found(id, name, home, pos));
            }
            BlockPos rest = entry.getBoolean(LOST) || level.getServer().getPlayerList().getPlayer(id) != null ? null : within(level, center, radius, entry.get(REST));
            if (rest != null) found.add(new Found(id, name, null, rest));
        });
        return found;
    }

    @Nullable
    private static BlockPos within(ServerLevel level, BlockPos center, int radius, @Nullable Tag tag) {
        GlobalPos pos = tag == null ? null : GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag).result().orElse(null);
        return pos != null && pos.dimension() == level.dimension() && pos.pos().closerThan(center, radius) ? pos.pos() : null;
    }

    /** The home is gone, or its owner will wake up at the spawn. */
    public void erase(Found found) {
        CompoundTag entry = players.get(found.owner);
        if (entry == null) return;
        if (found.home == null) entry.putBoolean(LOST, true);
        else entry.getCompound(HOMES).remove(found.home);
        setDirty();
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag entry = of(player.server).entry(player);
        GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, GlobalPos.of(player.level().dimension(), player.blockPosition())).result().ifPresent(tag -> entry.put(REST, tag));
        // nobody else sleeps on a protected land
        entry.putBoolean(LOST, HomeShields.of(player.serverLevel()).refuses(player));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag entry = of(player.server).entry(player);
        if (entry.getBoolean(LOST)) {
            Travel.Place spawn = Travel.Place.spawn(player);
            player.teleportTo(spawn.level(), spawn.pos().x, spawn.pos().y, spawn.pos().z, spawn.turn(), 0);
            Travel.say(player, false, "travel.repalamod.rest_lost");
        }
        entry.remove(REST);
        entry.remove(LOST);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        players.forEach((id, entry) -> tag.put(id.toString(), entry));
        return tag;
    }

    private static Homes load(CompoundTag tag) {
        Homes homes = new Homes();
        for (String id : tag.getAllKeys()) homes.players.put(UUID.fromString(id), tag.getCompound(id));
        return homes;
    }
}
