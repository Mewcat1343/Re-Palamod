package net.mew.repalamod.content.expedition;

import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.registry.DecorBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.mew.repalamod.content.dungeon.JarBlock;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A covered corridor between two halls, straight or with a bend. {@code side} is the way out of the first hall. */
public record Way(Hall from, Hall to, Direction side, int bend) {
    private static final int HEIGHT = 4;

    /** The middle of its ground, step by step, from wall to wall. */
    private List<BlockPos> path() {
        List<BlockPos> path = new ArrayList<>();
        BlockPos start = from.floor().relative(side, from.wall() + 1), end = to.floor().relative(side, -to.wall() - 1);
        int length = Math.abs(side.getAxis() == Direction.Axis.X ? end.getX() - start.getX() : end.getZ() - start.getZ());
        Direction turn = bend < 0 ? side.getCounterClockWise() : side.getClockWise();
        for (int i = 0; i <= length / 2; i++) path.add(start.relative(side, i));
        for (int i = 1; i <= Math.abs(bend); i++) path.add(start.relative(side, length / 2).relative(turn, i));
        for (int i = length / 2 + 1; i <= length; i++) path.add(start.relative(side, i).relative(turn, Math.abs(bend)));
        return path;
    }

    private static Set<BlockPos> around(List<BlockPos> path, int reach) {
        Set<BlockPos> around = new LinkedHashSet<>();
        for (BlockPos step : path) for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) around.add(step.offset(x, 0, z));
        return around;
    }

    private boolean free(BlockPos pos) {
        return !from.covers(pos) && !to.covers(pos);
    }

    public BoundingBox box() {
        int x0 = Integer.MAX_VALUE, z0 = x0, x1 = Integer.MIN_VALUE, z1 = x1;
        for (BlockPos step : path()) {
            x0 = Math.min(x0, step.getX() - 2);
            z0 = Math.min(z0, step.getZ() - 2);
            x1 = Math.max(x1, step.getX() + 2);
            z1 = Math.max(z1, step.getZ() + 2);
        }
        return new BoundingBox(x0, from.floor().getY(), z0, x1, from.floor().getY() + HEIGHT + 1, z1);
    }

    boolean holds(BlockPos pos) {
        int y = pos.getY() - from.floor().getY();
        return y >= -1 && y <= HEIGHT + 1 && around(path(), 2).contains(pos.atY(from.floor().getY()));
    }

    private Map<BlockPos, BlockState> plan() {
        Map<BlockPos, BlockState> plan = new HashMap<>();
        BossKind kind = from.kind();
        RoomTheme theme = RoomTheme.of(kind);
        List<BlockPos> path = path();
        RandomSource random = RandomSource.create(path.get(0).asLong());
        Set<BlockPos> ground = around(path, 1);
        for (BlockPos pos : around(path, 2)) {
            if (!free(pos)) continue;
            boolean inside = ground.contains(pos);
            int step = Math.floorMod(pos.getX() + pos.getZ(), 6);
            plan.put(pos, state(inside ? random.nextInt(4) == 0 ? theme.worn() : theme.floor() : theme.wall()));
            for (int y = 1; y <= HEIGHT; y++) plan.put(pos.above(y), inside ? Blocks.AIR.defaultBlockState() : state(y == 1 || y == HEIGHT ? theme.trim() : step == 0 ? theme.pillar() : theme.wall()));
            plan.put(pos.above(HEIGHT + 1), state(theme.wall()));
        }
        for (int i = 0; i < path.size(); i++) if (i % 4 == 2) plan.put(path.get(i).above(HEIGHT + 1), state(theme.light()));
        // something to break and something to open, never across the way
        int straight = path.size() / 2 - Math.abs(bend) / 2 - 1;
        Direction along = side.getClockWise();
        for (int i = 1; i < straight; i += 3) {
            boolean right = random.nextBoolean(), barrel = random.nextInt(3) == 0;
            BlockPos place = path.get(i).relative(along, right ? 1 : -1).above();
            if (plan.containsKey(place)) plan.put(place, barrel ? Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, right ? along.getOpposite() : along) : DecorBlocks.get(theme.jar()).defaultBlockState().setValue(JarBlock.SHAPE, 1 + random.nextInt(6)));
        }
        return plan;
    }

    private static BlockState state(net.minecraft.world.level.block.Block block) {
        return HallDecor.persistent(block.defaultBlockState());
    }

    /** {@code area} limits what is written, null for everything. */
    public void build(WorldGenLevel level, @Nullable BoundingBox area) {
        plan().forEach((pos, state) -> {
            if (pos.getY() == from.floor().getY()) Hall.foot(level, pos, RoomTheme.of(from.kind()).wall(), area);
            Hall.set(level, pos, state, area, from.kind());
        });
    }

    void mend(net.minecraft.server.level.ServerLevel level) {
        Hall.mend(level, plan(), from.kind());
    }
}
