package net.mew.repalamod.content.cave;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Where a cavern lies and what shape it has, from the seed alone: each chunk can then dig its own part of it.
 * The world is cut in large squares that hold one cavern at most, which never leaves its square.
 */
public final class Cavern {
    private static final int CELL = 576, MARGIN = 104;
    /** The share of the squares that hold one: about 7 out of 10 on a scale of rarity. */
    private static final double CHANCE = 0.2D;
    private static final long SALT = 0x46414C4C454E44L;
    /** Where a lake of the aquatic stratum begins on a scale from -1 to 1, and how much deeper than its shore it gets. */
    private static final double LAKE = 0.02D;
    private static final int DEEPEST = 4;
    /** Beyond its edge the rock is still dressed, then nothing. */
    static final double SKIN = 5;

    public final Stratum stratum;
    public final int x, z;
    final int radius, height;
    final long seed;
    private final SimplexNoise noise;
    private final List<Room> rooms = new ArrayList<>();

    /** One column of the cavern: the highest block of the ground, the lowest of the ceiling, how far from the middle (1 is the edge). */
    record Column(int floor, int ceiling, double way, boolean pool) {
        boolean open() {
            return way < 1 && ceiling - floor > 3;
        }
    }

    /** A sealed room behind the edge. {@code near} is where its passage opens, {@code edge} where the wall that closes it stands. */
    record Room(Direction side, int near, int edge, int floor) {
        static final int LENGTH = 11;
    }

    private Cavern(long seed, RandomSource random, int cellX, int cellZ) {
        this.seed = seed;
        int all = 0, pick;
        for (Stratum each : Stratum.values()) all += each.weight;
        pick = random.nextInt(all);
        Stratum chosen = Stratum.PLAINS;
        for (Stratum each : Stratum.values()) {
            chosen = each;
            if ((pick -= each.weight) < 0) break;
        }
        stratum = chosen;
        x = cellX * CELL + MARGIN + random.nextInt(CELL - 2 * MARGIN);
        z = cellZ * CELL + MARGIN + random.nextInt(CELL - 2 * MARGIN);
        radius = 42 + random.nextInt(22);
        height = 17 + random.nextInt(8);
        noise = new SimplexNoise(RandomSource.create(seed));
        Direction first = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (Direction side : new Direction[] {first, random.nextBoolean() ? first.getOpposite() : first.getClockWise()}) {
            int near = 0, edge = 0;
            for (int at = radius / 2; at < radius * 2 && edge == 0; at++) {
                double way = way(x + side.getStepX() * at, z + side.getStepZ() * at);
                if (near == 0 && way > 0.9D) near = at;
                if (way >= 1) edge = at;
            }
            rooms.add(new Room(side, near, edge, column(x + side.getStepX() * near, z + side.getStepZ() * near).floor));
        }
    }

    private static long mix(long seed, int cellX, int cellZ) {
        return Mth.getSeed(cellX, 71, cellZ) * 31 + (seed ^ SALT);
    }

    @Nullable
    private static Cavern ofCell(long seed, int cellX, int cellZ) {
        long own = mix(seed, cellX, cellZ);
        RandomSource random = RandomSource.create(own);
        return random.nextDouble() < CHANCE * Profiles.server().get(Rate.CAVERNS) ? new Cavern(own, random, cellX, cellZ) : null;
    }

    /** The cavern whose square holds this place. */
    @Nullable
    static Cavern around(long seed, int x, int z) {
        return ofCell(seed, Math.floorDiv(x, CELL), Math.floorDiv(z, CELL));
    }

    /** For the operators: the closest one, of this stratum if one is given. */
    @Nullable
    public static Cavern nearest(long seed, BlockPos from, @Nullable Stratum wanted) {
        Cavern best = null;
        int cellX = Math.floorDiv(from.getX(), CELL), cellZ = Math.floorDiv(from.getZ(), CELL);
        for (int ring = 0; ring <= 12 && best == null; ring++) for (int i = -ring; i <= ring; i++) for (int j = -ring; j <= ring; j++) {
            if (Math.max(Math.abs(i), Math.abs(j)) != ring) continue;
            Cavern cavern = ofCell(seed, cellX + i, cellZ + j);
            if (cavern != null && (wanted == null || cavern.stratum == wanted) && (best == null || cavern.distance(from) < best.distance(from))) best = cavern;
        }
        return best;
    }

    private double distance(BlockPos from) {
        return Math.hypot(from.getX() - x, from.getZ() - z);
    }

    boolean reaches(int minX, int minZ) {
        return Math.hypot(minX + 8 - x, minZ + 8 - z) < radius * 1.22D + Room.LENGTH + 16;
    }

    List<Room> rooms() {
        return rooms;
    }

    /** A place to stand near the middle. */
    public BlockPos middle() {
        return new BlockPos(x, column(x, z).floor + 1, z);
    }

    double noise(double at, double by, double scale) {
        return noise.getValue(at / scale, by / scale);
    }

    /** How far this column is from the middle, 1 at the edge, which wanders. */
    double way(int blockX, int blockZ) {
        return Math.hypot(blockX - x, blockZ - z) / (radius * (1 + 0.2D * noise(blockX, blockZ, 42)));
    }

    Column column(int blockX, int blockZ) {
        double way = way(blockX, blockZ), inner = Math.min(1, way);
        int level = stratum.floor;
        int floor = (int) Math.round(level + 2.6D * noise(blockX + 900, blockZ, 26) + 5 * Math.pow(inner, 8));
        double wet = noise(blockX, blockZ + 700, 22);
        boolean pool = false;
        if (stratum == Stratum.AQUATIC && way < 0.9D) {
            // lakes that deepen towards their middle, and the dry land between them
            if (wet > LAKE) {
                pool = true;
                floor = level - 3 - (int) Math.min(DEEPEST, (wet - LAKE) * 9);
            } else if (wet > LAKE - 0.25D) floor = Math.max(floor, level - 1);
        }
        if ((stratum == Stratum.TOXIC || stratum == Stratum.VOLCANIC) && way < 0.88D) {
            // the liquid lies one block under a flat shore
            if (wet > 0.42D) {
                pool = true;
                floor = level - 3;
            } else if (wet > 0.22D) floor = Math.max(floor, level - 1);
        }
        int ceiling = (int) Math.round(level + 6 + height * Math.sqrt(1 - inner * inner) + 2.5D * noise(blockX, blockZ + 300, 14));
        // pillars from the ground to the roof
        if (!pool && stratum != Stratum.PLAINS && noise(blockX + 400, blockZ + 400, 15) > 0.86D) ceiling = floor;
        return new Column(floor, ceiling, way, pool);
    }

    /** Whether water falls from the roof into the lake of this column. */
    boolean falls(int blockX, int blockZ, Column column) {
        return stratum == Stratum.AQUATIC && column.pool && column.open() && noise(blockX + 1300, blockZ - 1300, 7) > 0.8D;
    }

    int liquid() {
        return stratum.floor - 2;
    }

    int bottom() {
        return stratum.floor - 8;
    }

    int top() {
        return stratum.floor + 6 + height + 6;
    }
}
