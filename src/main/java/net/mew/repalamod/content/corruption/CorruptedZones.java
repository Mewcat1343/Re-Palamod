package net.mew.repalamod.content.corruption;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * The corrupted lands of the overworld. Each one is a stain that grows around the block it came from, by fits and
 * starts, until it is purified. Chunks that are not loaded catch up when they are.
 *
 * <p>No figure of Paladium is published for this: the speeds and the sizes are choices of this mod.
 */
public final class CorruptedZones extends SavedData {
    private static final String NAME = "repalamod_corruption";
    public static final int LARGEST = 512, MOST = 8;
    /** Ticks for one more block around, before the pulses and the setting of the world. */
    private static final int STEP = 80;
    /** Ticks for one block less, and the purity that pushes instead of slowing down. */
    private static final int BACK = 40;
    public static final int PUSH = 256, MOST_PURITY = 4096;
    /** Columns changed in a tick. */
    private static final int WORK = 80;
    /** One chance a day in that many that a new land appears, and how far from the spawn. */
    private static final int BIRTH = 10, NEAREST = 1500, FARTHEST = 3000;

    public enum Pace {
        SLOW(0.35F), STEADY(1), FAST(2.6F);

        final float speed;

        Pace(float speed) {
            this.speed = speed;
        }
    }

    public static final class Zone {
        final int x, z;
        private final float shape;
        float radius, widest;
        int purity;
        boolean pushed;
        Pace pace = Pace.STEADY;
        private int pulse = 2400;

        Zone(int x, int z, float shape) {
            this.x = x;
            this.z = z;
            this.shape = shape;
        }

        /** The edge is never a true circle. */
        private float edge(double angle) {
            return (float) (0.84 + 0.16 * (Math.sin(3 * angle + shape) + Math.sin(5 * angle + 2 * shape) + Math.sin(9 * angle - shape)) / 3);
        }

        /** Blocks from the edge: negative inside. */
        public double depth(double px, double pz) {
            double dx = px - x - 0.5, dz = pz - z - 0.5;
            return Math.sqrt(dx * dx + dz * dz) - radius * edge(Math.atan2(dz, dx));
        }

        public int radius() {
            return Math.round(radius);
        }

        public int purity() {
            return purity;
        }

        public Pace pace() {
            return pace;
        }

        /** 0 it spreads, 1 it is slowed down, 2 it goes back. */
        public int fight() {
            return purity == 0 ? 0 : pushed ? 2 : 1;
        }

        public void purify(int points) {
            purity = Math.min(MOST_PURITY, purity + points);
            if (purity >= PUSH) pushed = true;
        }

        private void tick(RandomSource random, boolean active) {
            if (!active) {
                // the event is over: the land heals quickly
                radius -= 0.25F;
                return;
            }
            if (--pulse <= 0) {
                pace = Pace.values()[random.nextInt(3)];
                pulse = 1200 + random.nextInt(4800);
            }
            if (purity > 0 && pushed) {
                radius -= 1.0F / BACK;
                if (random.nextInt(BACK) == 0) purity--;
            } else {
                radius = Math.min(LARGEST, radius + pace.speed * (float) Profiles.server().get(Rate.CORRUPTION) * (purity > 0 ? 0.2F : 1) / STEP);
                if (purity > 0 && random.nextInt(20) == 0) purity--;
            }
            if (purity == 0) pushed = false;
            widest = Math.max(widest, radius);
        }
    }

    private final List<Zone> zones = new ArrayList<>();
    /** Those that are gone: the chunks that were away still have to heal. */
    private final List<Zone> healed = new ArrayList<>();
    private final LongArrayFIFOQueue columns = new LongArrayFIFOQueue();

    public static CorruptedZones of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(CorruptedZones::load, CorruptedZones::new, NAME);
    }

    public List<Zone> zones() {
        return zones;
    }

    /** The land around that block, unless it stands in one already. */
    public void start(BlockPos pos) {
        if (zones.size() >= MOST || zones.stream().anyMatch(zone -> zone.depth(pos.getX(), pos.getZ()) < 0)) return;
        Zone zone = new Zone(pos.getX(), pos.getZ(), (pos.getX() * 31 + pos.getZ()) % 63 / 10.0F);
        zone.radius = zone.widest = 3;
        zones.add(zone);
        ring(zone, 0, 3);
        setDirty();
    }

    /** The nearest land whose edge is that close, or the one around. */
    @Nullable
    public Zone near(double x, double z, double reach) {
        Zone nearest = null;
        for (Zone zone : zones) if (zone.depth(x, z) <= reach && (nearest == null || zone.depth(x, z) < nearest.depth(x, z))) nearest = zone;
        return nearest;
    }

    public boolean inside(double x, double z) {
        return near(x, z, 0) != null;
    }

    void tick(ServerLevel level) {
        boolean active = Corruption.active(level);
        if (active && level.getGameTime() % 24_000 == 12_000 && zones.size() < MOST / 2 && level.random.nextInt(BIRTH) == 0) appear(level);
        for (Zone zone : List.copyOf(zones)) {
            int before = (int) (zone.radius * 2);
            zone.tick(level.random, active);
            setDirty();
            int now = (int) (zone.radius * 2);
            if (before != now) ring(zone, Math.min(before, now) / 2.0F, Math.max(before, now) / 2.0F);
            if (zone.radius > 0) continue;
            zones.remove(zone);
            ring(zone, 0, 2);
            healed.add(zone);
            if (healed.size() > 32) healed.remove(0);
        }
        for (int i = 0, done = 0; i < 4000 && done < WORK && !columns.isEmpty(); i++) {
            long column = columns.dequeueLong();
            if (settle(level, ChunkPos.getX(column), ChunkPos.getZ(column))) done++;
        }
    }

    /** In one of the four far corners of the world. */
    void appear(ServerLevel level) {
        BlockPos spawn = level.getSharedSpawnPos();
        int far = NEAREST + level.random.nextInt(FARTHEST - NEAREST);
        int x = spawn.getX() + (level.random.nextBoolean() ? far : -far), z = spawn.getZ() + (level.random.nextBoolean() ? 1 : -1) * (NEAREST + level.random.nextInt(FARTHEST - NEAREST));
        if (!level.getWorldBorder().isWithinBounds(new BlockPos(x, 0, z))) return;
        start(new BlockPos(x, 0, z));
        level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("corruption.repalamod.awake").withStyle(ChatFormatting.DARK_PURPLE), false);
    }

    /** Every column between two sizes of the stain. */
    private void ring(Zone zone, float from, float to) {
        int steps = Math.max(12, Mth.ceil(to * 9));
        long last = Long.MIN_VALUE;
        for (int i = 0; i < steps; i++) {
            double angle = Math.PI * 2 * i / steps;
            float edge = zone.edge(angle);
            for (float r = from * edge; r <= to * edge + 0.5F; r += 0.5F) {
                long column = ChunkPos.asLong(Mth.floor(zone.x + 0.5 + Math.cos(angle) * r), Mth.floor(zone.z + 0.5 + Math.sin(angle) * r));
                if (column != last) columns.enqueue(column);
                last = column;
            }
        }
    }

    /** What was missed while the chunk was away. */
    void catchUp(ChunkPos chunk) {
        if (Stream.concat(zones.stream(), healed.stream()).noneMatch(zone -> Math.hypot(zone.x - chunk.getMiddleBlockX(), zone.z - chunk.getMiddleBlockZ()) < zone.widest + 16)) return;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) columns.enqueue(ChunkPos.asLong(chunk.getBlockX(x), chunk.getBlockZ(z)));
    }

    /** Takes the ground and the trees of a column, or gives them back. */
    boolean settle(ServerLevel level, int x, int z) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
        if (chunk == null) return false;
        boolean taken = inside(x + 0.5, z + 0.5);
        int ground = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15), z);
        for (int i = 0; i < 48 && ground < 4 && pos.getY() > level.getMinBuildHeight(); i++, pos.move(0, -1, 0)) {
            BlockState state = chunk.getBlockState(pos);
            if (state.is(ModBlocks.CORRUPTED_BLOCK.get())) {
                CorruptedBlock.Origin origin = state.getValue(CorruptedBlock.ORIGIN);
                if (!origin.isTree()) ground++;
                if (!taken && origin != CorruptedBlock.Origin.NONE) level.setBlock(pos, origin.healed(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                continue;
            }
            if (state.isAir()) continue;
            if (!taken) {
                if (state.isSolidRender(level, pos)) ground++;
                continue;
            }
            CorruptedBlock.Origin origin = CorruptedBlock.Origin.of(state);
            if (origin != null) {
                if (state.isSolidRender(level, pos) && !origin.isTree()) ground++;
                level.setBlock(pos, ModBlocks.CORRUPTED_BLOCK.get().defaultBlockState().setValue(CorruptedBlock.ORIGIN, origin), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            } else if (state.getBlock() instanceof BushBlock && state.canBeReplaced()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            } else if (state.isSolidRender(level, pos)) {
                // a roof or a wall of the players: what is under it is safe
                return true;
            }
        }
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.put("Zones", write(zones));
        tag.put("Healed", write(healed));
        return tag;
    }

    private static ListTag write(List<Zone> zones) {
        ListTag list = new ListTag();
        for (Zone zone : zones) {
            CompoundTag one = new CompoundTag();
            one.putInt("X", zone.x);
            one.putInt("Z", zone.z);
            one.putFloat("Shape", zone.shape);
            one.putFloat("Radius", zone.radius);
            one.putFloat("Widest", zone.widest);
            one.putInt("Purity", zone.purity);
            one.putBoolean("Pushed", zone.pushed);
            one.putInt("Pace", zone.pace.ordinal());
            one.putInt("Pulse", zone.pulse);
            list.add(one);
        }
        return list;
    }

    private static CorruptedZones load(CompoundTag tag) {
        CorruptedZones zones = new CorruptedZones();
        read(tag.getList("Zones", Tag.TAG_COMPOUND), zones.zones);
        read(tag.getList("Healed", Tag.TAG_COMPOUND), zones.healed);
        return zones;
    }

    private static void read(ListTag list, List<Zone> zones) {
        for (Tag each : list) {
            CompoundTag one = (CompoundTag) each;
            Zone zone = new Zone(one.getInt("X"), one.getInt("Z"), one.getFloat("Shape"));
            zone.radius = one.getFloat("Radius");
            zone.widest = one.getFloat("Widest");
            zone.purity = one.getInt("Purity");
            zone.pushed = one.getBoolean("Pushed");
            zone.pace = Pace.values()[Mth.clamp(one.getInt("Pace"), 0, 2)];
            zone.pulse = one.getInt("Pulse");
            zones.add(zone);
        }
    }
}
