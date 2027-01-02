package net.mew.repalamod.content.alignment;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.faction.Faction;
import net.mew.repalamod.content.faction.Factions;
import net.mew.repalamod.content.faction.Side;
import net.mew.repalamod.content.hub.Hub.Ask;
import net.mew.repalamod.content.quest.Quests;
import net.mew.repalamod.content.travel.Travel;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Order against Chaos: each faction, or each player alone, takes a side, and the overworld is won chunk by chunk from
 * the camp of that side. A chunk is taken by standing in it, next to what the side already holds; what gets closed in
 * comes along. Paladium published no figures: the durations and the bonus are choices of this mod.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Alignments extends SavedData {
    /** Chunks from the spawn of the world to each camp, and how far a camp goes around its nexus. */
    static final int AWAY = 20, CAMP = 2, CORE = 1;
    /** Seconds to take a chunk of nobody, and one of the other side. Three players are the most that help. */
    static final int FREE = 30, TAKEN = 60, HELP = 3;
    /** The largest enclave that falls at once. */
    static final int ENCLAVE = 64;
    /** What the side that holds the most land wins on the experience of the jobs, in percent. */
    public static final int BONUS = 10;
    private static final long CHANGE = 3 * Quests.DAY, WARNING = 60_000;
    public static final int REACH = 9, MAP = 2 * REACH + 1, BEST = 6;
    private static final String FILE = "repalamod_alignment";

    /** A faction or a player alone. */
    private record Choice(Alignment side, long since) {}

    private static final class Score {
        private String name = "?";
        private int captures;
    }

    private static final class Progress {
        private final Alignment side;
        private int seconds;
        private boolean contested;

        private Progress(Alignment side) {
            this.side = side;
        }
    }

    public record Line(String name, int side, int captures) {
        Line(FriendlyByteBuf buffer) {
            this(buffer.readUtf(), buffer.readVarInt(), buffer.readVarInt());
        }
    }

    /**
     * {@code side}: -1 before the choice. {@code delay}: seconds before it can change. {@code land}: around the player,
     * 0 for nobody, 1 and 2 for the sides, 3 and 4 for their camps.
     */
    public record View(int side, boolean chooses, int delay, int[] held, int captures, int[] camps, byte[] land, List<Line> best, Component message) {
        public View(FriendlyByteBuf b) {
            this(b.readVarInt() - 1, b.readBoolean(), b.readVarInt(), b.readVarIntArray(), b.readVarInt(), b.readVarIntArray(), b.readByteArray(MAP * MAP), b.readList(Line::new), b.readComponent());
        }

        public void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(side + 1).writeBoolean(chooses);
            buffer.writeVarInt(delay).writeVarIntArray(held).writeVarInt(captures).writeVarIntArray(camps).writeByteArray(land);
            buffer.writeCollection(best, (b, line) -> b.writeUtf(line.name).writeVarInt(line.side).writeVarInt(line.captures));
            buffer.writeComponent(message);
        }
    }

    private final Map<UUID, Choice> choices = new HashMap<>();
    private final Map<UUID, Score> scores = new HashMap<>();
    private final Map<Long, Alignment> land = new HashMap<>();
    /** The middle chunk of each camp, and the height of its floor once it is built. */
    private final ChunkPos[] camps = new ChunkPos[2];
    private final int[] floors = new int[2];
    private final Map<Long, Progress> progress = new HashMap<>();
    private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();
    private static final long[] WARNED = new long[2];

    public static Alignments of(MinecraftServer server) {
        Alignments found = server.overworld().getDataStorage().computeIfAbsent(Alignments::load, Alignments::new, FILE);
        if (found.camps[0] == null) found.place(new ChunkPos(server.overworld().getSharedSpawnPos()));
        return found;
    }

    public static boolean on() {
        return Profiles.server().is(Toggle.ALIGNMENT);
    }

    void place(ChunkPos spawn) {
        camps[0] = new ChunkPos(spawn.x - AWAY, spawn.z);
        camps[1] = new ChunkPos(spawn.x + AWAY, spawn.z);
        setDirty();
    }

    // --- Sides -------------------------------------------------------------------------------------------------------

    /** A faction goes together. Before it chooses, its members keep the side they had. */
    @Nullable
    public static Alignment side(ServerPlayer player) {
        if (!on()) return null;
        Alignments all = of(player.server);
        Choice choice = all.choices.get(Side.of(player).id());
        if (choice == null) choice = all.choices.get(player.getUUID());
        return choice == null ? null : choice.side;
    }

    /** Killing somebody of one's own side counts for nothing. */
    public static boolean together(ServerPlayer a, ServerPlayer b) {
        Alignment side = side(a);
        return side != null && side == side(b);
    }

    /** What the jobs of this player are multiplied by. */
    public static double factor(ServerPlayer player) {
        Alignment side = side(player);
        return side != null && of(player.server).leading() == side ? 1 + BONUS / 100.0 : 1;
    }

    @Nullable
    Alignment leading() {
        int order = held(Alignment.ORDER), chaos = held(Alignment.CHAOS);
        return order == chaos ? null : order > chaos ? Alignment.ORDER : Alignment.CHAOS;
    }

    /** Without the camp. */
    int held(Alignment side) {
        int count = 0;
        for (Alignment each : land.values()) if (each == side) count++;
        return count;
    }

    private static boolean chooses(ServerPlayer player) {
        Faction faction = Profiles.server().is(Toggle.FACTIONS) ? Factions.of(player.server).of(player) : null;
        return faction == null || faction.leader().equals(player.getUUID());
    }

    private Component join(ServerPlayer player, @Nullable Alignment side, long now) {
        if (side == null) return CommonComponents.EMPTY;
        if (!chooses(player)) return text("not_leader").withStyle(ChatFormatting.RED);
        UUID id = Side.of(player).id();
        Choice before = choices.get(id);
        if (before != null && (before.side == side || now - before.since < CHANGE)) return before.side == side ? CommonComponents.EMPTY : text("too_soon").withStyle(ChatFormatting.RED);
        choices.put(id, new Choice(side, now));
        setDirty();
        Component joined = text("joined", Side.of(player).name(), side.title());
        player.server.getPlayerList().broadcastSystemMessage(joined, false);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1, side == Alignment.ORDER ? 1.2F : 0.7F);
        return CommonComponents.EMPTY;
    }

    static MutableComponent text(String key, Object... values) {
        return Component.translatable("alignment.repalamod." + key, values);
    }

    // --- Land --------------------------------------------------------------------------------------------------------

    /** The camp this chunk belongs to. */
    @Nullable
    Alignment camp(int x, int z) {
        for (Alignment side : Alignment.values()) {
            ChunkPos camp = camps[side.ordinal()];
            if (camp != null && Math.abs(camp.x - x) <= CAMP && Math.abs(camp.z - z) <= CAMP) return side;
        }
        return null;
    }

    @Nullable
    Alignment owner(int x, int z) {
        Alignment camp = camp(x, z);
        return camp != null ? camp : land.get(ChunkPos.asLong(x, z));
    }

    boolean mayTake(int x, int z, Alignment side) {
        if (camp(x, z) != null || owner(x, z) == side) return false;
        return owner(x + 1, z) == side || owner(x - 1, z) == side || owner(x, z + 1) == side || owner(x, z - 1) == side;
    }

    /** One chunk, then whatever it closes in. Gives how many were won in all. */
    int take(int x, int z, Alignment side) {
        land.put(ChunkPos.asLong(x, z), side);
        int won = 1;
        int[][] around = {{x + 1, z}, {x - 1, z}, {x, z + 1}, {x, z - 1}};
        for (int[] next : around) for (long inside : enclave(next[0], next[1], side)) {
            land.put(inside, side);
            won++;
        }
        setDirty();
        return won;
    }

    /** The chunks that are not of this side around a place, or none when they reach out too far or to the other camp. */
    private Set<Long> enclave(int x, int z, Alignment side) {
        Set<Long> seen = new HashSet<>();
        if (owner(x, z) == side) return seen;
        ArrayDeque<Long> open = new ArrayDeque<>();
        open.add(ChunkPos.asLong(x, z));
        seen.add(open.peek());
        while (!open.isEmpty()) {
            long at = open.poll();
            int atX = ChunkPos.getX(at), atZ = ChunkPos.getZ(at);
            if (seen.size() > ENCLAVE || camp(atX, atZ) != null) return Set.of();
            int[][] around = {{atX + 1, atZ}, {atX - 1, atZ}, {atX, atZ + 1}, {atX, atZ - 1}};
            for (int[] next : around) {
                long key = ChunkPos.asLong(next[0], next[1]);
                if (owner(next[0], next[1]) != side && seen.add(key)) open.add(key);
            }
        }
        return seen;
    }

    // --- The clock ---------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 20 != 13) return;
        if (on()) of(event.getServer()).second(event.getServer().overworld());
        else if (!BARS.isEmpty()) clearBars();
    }

    private void second(ServerLevel level) {
        for (Alignment side : Alignment.values()) if (floors[side.ordinal()] == 0) build(level, side);
        Map<Long, int[]> here = new HashMap<>();
        Map<UUID, Alignment> sides = new HashMap<>();
        for (ServerPlayer player : level.players()) {
            Alignment side = player.isSpectator() || !player.isAlive() ? null : side(player);
            if (side == null) continue;
            sides.put(player.getUUID(), side);
            here.computeIfAbsent(player.chunkPosition().toLong(), chunk -> new int[2])[side.ordinal()]++;
        }
        progress.keySet().removeIf(chunk -> !here.containsKey(chunk) || here.get(chunk)[progress.get(chunk).side.ordinal()] == 0);
        here.forEach((chunk, count) -> {
            int x = ChunkPos.getX(chunk), z = ChunkPos.getZ(chunk);
            boolean contested = count[0] > 0 && count[1] > 0;
            Progress now = progress.get(chunk);
            if (now != null) now.contested = contested;
            if (contested) return;
            Alignment side = count[0] > 0 ? Alignment.ORDER : Alignment.CHAOS;
            if (!mayTake(x, z, side)) {
                progress.remove(chunk);
                return;
            }
            if (now == null) progress.put(chunk, now = new Progress(side));
            now.seconds += Math.min(HELP, count[side.ordinal()]);
            if (now.seconds < needed(x, z)) return;
            progress.remove(chunk);
            won(level, x, z, side);
        });
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) show(player, player.level() == level ? progress.get(player.chunkPosition().toLong()) : null);
    }

    private int needed(int x, int z) {
        return owner(x, z) == null ? FREE : TAKEN;
    }

    private void won(ServerLevel level, int x, int z, Alignment side) {
        boolean stolen = owner(x, z) != null;
        int won = take(x, z, side);
        for (ServerPlayer player : level.players()) {
            if (!player.chunkPosition().equals(new ChunkPos(x, z)) || player.isSpectator() || side(player) != side) continue;
            Score score = scores.computeIfAbsent(player.getUUID(), id -> new Score());
            score.name = player.getGameProfile().getName();
            score.captures += won;
            Factions.earn(player, 2 * won);
            ItemStack shard = new ItemStack(side.shard());
            if (!player.getInventory().add(shard)) player.drop(shard, false);
            player.sendSystemMessage(text(won > 1 ? "enclave" : "won", won, side.title()).withStyle(ChatFormatting.WHITE));
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, side == Alignment.ORDER ? 1.3F : 0.7F);
        }
        long now = System.currentTimeMillis();
        if (!stolen || now - WARNED[side.other().ordinal()] < WARNING) return;
        WARNED[side.other().ordinal()] = now;
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) if (side(player) == side.other()) player.sendSystemMessage(text("lost", x * 16 + 8, z * 16 + 8).withStyle(ChatFormatting.RED));
    }

    /** A bar at the top, and the edge of the chunk in the colour of the side. */
    private void show(ServerPlayer player, @Nullable Progress now) {
        ServerBossEvent bar = BARS.get(player.getUUID());
        if (now == null) {
            if (bar != null) bar.removeAllPlayers();
            BARS.remove(player.getUUID());
            return;
        }
        if (bar == null) {
            BARS.put(player.getUUID(), bar = new ServerBossEvent(CommonComponents.EMPTY, BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.NOTCHED_10));
            bar.addPlayer(player);
        }
        ChunkPos chunk = player.chunkPosition();
        bar.setColor(now.contested ? BossEvent.BossBarColor.RED : now.side.bar);
        bar.setProgress(Math.min(1, now.seconds / (float) needed(chunk.x, chunk.z)));
        bar.setName(now.contested ? text("contested").withStyle(ChatFormatting.RED) : text("taking", now.side.title()));
        DustParticleOptions dust = new DustParticleOptions(Vec3.fromRGB24(now.side.color & 0xFFFFFF).toVector3f(), 1.4F);
        for (int i = 0; i <= 16; i += 2) for (int edge = 0; edge < 4; edge++) {
            double x = chunk.getMinBlockX() + (edge == 0 ? 0 : edge == 1 ? 16 : i), z = chunk.getMinBlockZ() + (edge == 2 ? 0 : edge == 3 ? 16 : i);
            player.serverLevel().sendParticles(player, dust, true, x, player.getY() + 0.4, z, 1, 0, 0.3, 0, 0);
        }
    }

    private static void clearBars() {
        BARS.values().forEach(ServerBossEvent::removeAllPlayers);
        BARS.clear();
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        ServerBossEvent bar = BARS.remove(event.getEntity().getUUID());
        if (bar != null) bar.removeAllPlayers();
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        BARS.clear();
    }

    /** Says whose land one walks into. Before the message of the factions, which says more. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMove(EntityEvent.EnteringSection event) {
        if (!event.didChunkChange() || !(event.getEntity() instanceof ServerPlayer player) || player.connection == null || player.level().dimension() != Level.OVERWORLD || !on()) return;
        Alignments all = of(player.server);
        Alignment from = all.owner(event.getOldPos().x(), event.getOldPos().z()), to = all.owner(event.getNewPos().x(), event.getNewPos().z());
        if (from == to) return;
        player.displayClientMessage(to == null ? text("nobody").withStyle(ChatFormatting.GRAY) : text("land", to.title()), true);
    }

    // --- The camps ---------------------------------------------------------------------------------------------------

    /** Once somebody comes near, on ground where nobody lives: otherwise the camp moves further out. */
    private void build(ServerLevel level, Alignment side) {
        ChunkPos camp = camps[side.ordinal()];
        if (level.players().stream().noneMatch(player -> player.blockPosition().atY(0).closerThan(camp.getMiddleBlockPosition(0), 128))) return;
        for (int x = -CORE; x <= CORE; x++) for (int z = -CORE; z <= CORE; z++) if (!level.hasChunk(camp.x + x, camp.z + z)) return;
        settle(level, side);
    }

    /** What was won around a former place is kept. */
    private boolean settle(ServerLevel level, Alignment side) {
        ChunkPos camp = camps[side.ordinal()];
        boolean free = Camps.isFree(level, camp);
        if (free) floors[side.ordinal()] = Camps.build(level, side, camp.getMiddleBlockPosition(0));
        else camps[side.ordinal()] = new ChunkPos(camp.x + (side == Alignment.ORDER ? -2 * CAMP - 1 : 2 * CAMP + 1), camp.z);
        setDirty();
        return free;
    }

    /** Nobody digs in the middle of a camp. */
    private static boolean refuses(@Nullable Player player, LevelAccessor accessor, BlockPos pos) {
        if (!(accessor instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || !on() || player != null && player.isCreative() && player.hasPermissions(2)) return false;
        return of(level.getServer()).core(pos);
    }

    private boolean core(BlockPos pos) {
        for (int i = 0; i < 2; i++) if (floors[i] != 0 && Math.abs(camps[i].x - (pos.getX() >> 4)) <= CORE && Math.abs(camps[i].z - (pos.getZ() >> 4)) <= CORE) return pos.getY() > floors[i] - 16;
        return false;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!refuses(event.getPlayer(), event.getLevel(), event.getPos())) return;
        event.setCanceled(true);
        event.getPlayer().displayClientMessage(text("camp_kept").withStyle(ChatFormatting.RED), true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!refuses(event.getEntity() instanceof Player player ? player : null, event.getLevel(), event.getPos())) return;
        event.setCanceled(true);
        if (event.getEntity() instanceof Player player) player.displayClientMessage(text("camp_kept").withStyle(ChatFormatting.RED), true);
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel level) event.getAffectedBlocks().removeIf(pos -> refuses(null, level, pos));
    }

    // --- The page ----------------------------------------------------------------------------------------------------

    public View answer(ServerPlayer player, Ask ask) {
        long now = Quests.now();
        Component message = switch (ask.action()) {
            case JOIN -> join(player, Alignment.of(ask.first()), now);
            case SET_HOME -> visit(player);
            default -> CommonComponents.EMPTY;
        };
        Alignment side = side(player);
        Choice choice = choices.get(Side.of(player).id());
        ChunkPos at = player.level().dimension() == Level.OVERWORLD ? player.chunkPosition() : camps[side == null ? 0 : side.ordinal()];
        byte[] map = new byte[MAP * MAP];
        for (int i = 0; i < map.length; i++) {
            int x = at.x + i % MAP - REACH, z = at.z + i / MAP - REACH;
            Alignment owner = owner(x, z);
            if (owner != null) map[i] = (byte) (owner.ordinal() + (camp(x, z) != null ? 3 : 1));
        }
        int[] places = new int[4];
        for (int i = 0; i < 2; i++) {
            places[2 * i] = camps[i].getMiddleBlockX();
            places[2 * i + 1] = camps[i].getMiddleBlockZ();
        }
        Score own = scores.get(player.getUUID());
        List<Line> best = scores.entrySet().stream().sorted(Comparator.comparingInt((Map.Entry<UUID, Score> entry) -> entry.getValue().captures).reversed()).limit(BEST)
                .map(entry -> new Line(entry.getValue().name, sideOf(player.server, entry.getKey()), entry.getValue().captures)).toList();
        return new View(side == null ? -1 : side.ordinal(), chooses(player), choice == null ? 0 : (int) Math.max(0, (choice.since + CHANGE - now) / 1000), new int[] {held(Alignment.ORDER), held(Alignment.CHAOS)},
                own == null ? 0 : own.captures, places, map, best, message);
    }

    /** For somebody who may be away. */
    private int sideOf(MinecraftServer server, UUID player) {
        Choice choice = null;
        if (Profiles.server().is(Toggle.FACTIONS)) for (Faction faction : Factions.of(server).all()) if (faction.members().containsKey(player)) choice = choices.get(faction.id);
        if (choice == null) choice = choices.get(player);
        return choice == null ? -1 : choice.side.ordinal();
    }

    private Component visit(ServerPlayer player) {
        Alignment side = side(player);
        if (side == null) return CommonComponents.EMPTY;
        Travel.start(player, () -> {
            ServerLevel level = player.server.overworld();
            // nobody may have seen it yet
            for (int i = 0; i < 12 && floors[side.ordinal()] == 0; i++) settle(level, side);
            if (floors[side.ordinal()] == 0) return null;
            return new Travel.Place(level, Vec3.atBottomCenterOf(camps[side.ordinal()].getMiddleBlockPosition(floors[side.ordinal()] + 1).offset(0, 0, 7)), 180);
        });
        return CommonComponents.EMPTY;
    }

    // --- Saved ---------------------------------------------------------------------------------------------------------

    @Override
    public CompoundTag save(CompoundTag tag) {
        for (Alignment side : Alignment.values()) {
            CompoundTag saved = new CompoundTag();
            saved.putLongArray("Land", land.entrySet().stream().filter(entry -> entry.getValue() == side).mapToLong(Map.Entry::getKey).toArray());
            if (camps[side.ordinal()] != null) saved.putLong("Camp", camps[side.ordinal()].toLong());
            saved.putInt("Floor", floors[side.ordinal()]);
            tag.put(side.id(), saved);
        }
        ListTag chosen = new ListTag();
        choices.forEach((id, choice) -> {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("Id", id);
            saved.putInt("Side", choice.side.ordinal());
            saved.putLong("Since", choice.since);
            chosen.add(saved);
        });
        tag.put("Choices", chosen);
        ListTag list = new ListTag();
        scores.forEach((id, score) -> {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("Id", id);
            saved.putString("Name", score.name);
            saved.putInt("Captures", score.captures);
            list.add(saved);
        });
        tag.put("Scores", list);
        return tag;
    }

    public static Alignments load(CompoundTag tag) {
        Alignments all = new Alignments();
        for (Alignment side : Alignment.values()) {
            CompoundTag saved = tag.getCompound(side.id());
            for (long chunk : saved.getLongArray("Land")) all.land.put(chunk, side);
            if (saved.contains("Camp")) all.camps[side.ordinal()] = new ChunkPos(saved.getLong("Camp"));
            all.floors[side.ordinal()] = saved.getInt("Floor");
        }
        for (Tag entry : tag.getList("Choices", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) entry;
            Alignment side = Alignment.of(saved.getInt("Side"));
            if (side != null) all.choices.put(saved.getUUID("Id"), new Choice(side, saved.getLong("Since")));
        }
        for (Tag entry : tag.getList("Scores", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) entry;
            Score score = new Score();
            score.name = saved.getString("Name");
            score.captures = saved.getInt("Captures");
            all.scores.put(saved.getUUID("Id"), score);
        }
        return all;
    }
}
