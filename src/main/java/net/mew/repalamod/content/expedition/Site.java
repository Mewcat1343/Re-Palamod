package net.mew.repalamod.content.expedition;

import net.mew.repalamod.content.boss.BossKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * A whole dungeon: the hall of the pedestal, then the next ones at the end of their corridors, the guardian in the last. The same place
 * and the same number always give the same plan.
 */
public record Site(List<Hall> halls, List<Way> ways) {
    public static final int MOST_HALLS = 5;
    /** From the pedestal: structures of the game reach no further than eight chunks. */
    private static final int RANGE = 112, TRIES = 30;

    public static Site of(BlockPos floor, BossKind kind, int size, int count) {
        RandomSource random = RandomSource.create(floor.asLong() * 31 + 7);
        count = Math.max(1, Math.min(count, Math.min(MOST_HALLS, ExpeditionRun.rooms(size))));
        List<Hall> halls = new ArrayList<>(List.of(new Hall(floor, kind, size, 0, count, null, null)));
        List<Way> ways = new ArrayList<>();
        while (halls.size() < count) {
            Hall from = halls.get(halls.size() - 1);
            boolean last = halls.size() == count - 1, found = false;
            for (int i = 0; i < TRIES && !found; i++) {
                Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                int next = last ? size : 1 + random.nextInt(size), length = 7 + random.nextInt(8), bend = random.nextInt(3) == 0 ? 0 : (4 + random.nextInt(6)) * (random.nextBoolean() ? 1 : -1);
                // the way in from the land stays where it was
                if (from.index() == 0 && side == Direction.SOUTH || from.back() == side) continue;
                BlockPos place = from.floor().relative(side, from.wall() + length + Hall.wall(next) + 2).relative(side.getClockWise(), bend);
                Hall to = new Hall(place, kind, next, halls.size(), count, side.getOpposite(), null);
                Hall left = from.leading(side);
                Way way = new Way(left, to, side, bend);
                if (Math.abs(place.getX() - floor.getX()) + to.reach() > RANGE || Math.abs(place.getZ() - floor.getZ()) + to.reach() > RANGE) continue;
                if (halls.stream().anyMatch(other -> other.index() != left.index() && (other.around().intersects(to.around()) || other.around().intersects(way.box())))) continue;
                if (ways.stream().anyMatch(other -> other.box().intersects(to.around()) || other.box().intersects(way.box()))) continue;
                halls.set(halls.size() - 1, left);
                halls.add(to);
                ways.add(way);
                found = true;
            }
            if (!found) break;
        }
        return new Site(List.copyOf(halls), List.copyOf(ways));
    }

    public Hall first() {
        return halls.get(0);
    }

    public Hall last() {
        return halls.get(halls.size() - 1);
    }

    /** The hall of a trial: the first in the first one, the guardian in the last one. */
    Hall of(int trial, int total) {
        return halls.get(Math.min(halls.size() - 1, trial * halls.size() / total));
    }

    /** With the walls, the grounds and the roofs. */
    boolean holds(BlockPos pos) {
        return halls.stream().anyMatch(hall -> hall.holds(pos)) || ways.stream().anyMatch(way -> way.holds(pos));
    }

    public boolean inside(Vec3 pos) {
        return halls.stream().anyMatch(hall -> hall.inside().contains(pos)) || ways.stream().anyMatch(way -> way.holds(BlockPos.containing(pos)));
    }

    public void build(WorldGenLevel level) {
        halls.forEach(hall -> hall.build(level, null));
        ways.forEach(way -> way.build(level, null));
    }

    void mend(ServerLevel level) {
        halls.forEach(hall -> hall.mend(level));
        ways.forEach(way -> way.mend(level));
    }

    void openAll(ServerLevel level) {
        first().openAll(level);
        for (Way way : ways) for (boolean entry : new boolean[] {false, true}) gate(level, way, entry, false);
    }

    /** The bars at one end of a corridor: where it leaves its hall, or where it comes in. */
    static void gate(ServerLevel level, Way way, boolean entry, boolean shut) {
        if (entry) way.to().gate(level, way.side().getOpposite(), shut);
        else way.from().gate(level, way.side(), shut);
    }
}
