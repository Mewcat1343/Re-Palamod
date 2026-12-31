package net.mew.repalamod.content.expedition;

import net.mew.repalamod.content.dungeon.JarBlock;
import net.mew.repalamod.registry.DecorBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A closed hall and the passage that leads to the next one. {@code floor} is the middle of its ground. */
record Room(ServerLevel level, BlockPos floor, RoomTheme theme, RoomKind kind) {
    static final int HALF = 11, HEIGHT = 8, STEP = 32;
    private static final int WALL = HALF + 1, PASSAGE = STEP - 2 * WALL;

    static Room at(ServerLevel level, int slot, int index, RoomTheme theme, RoomKind kind) {
        return new Room(level, new BlockPos(index * STEP, 64, slot * 128), theme, kind);
    }

    /** Overwrites whatever a former expedition left in the same place. */
    void build(RandomSource random, boolean first, boolean last) {
        for (int x = -WALL; x <= WALL; x++) {
            for (int z = -WALL; z <= WALL; z++) {
                boolean wall = Math.abs(x) == WALL || Math.abs(z) == WALL;
                for (int y = 0; y <= HEIGHT; y++) set(x, y, z, block(random, x, y, z, wall));
            }
        }
        if (kind != RoomKind.BOSS) for (int x : new int[] {-7, 7}) for (int z : new int[] {-7, 7}) pillar(x, z);
        if (kind == RoomKind.BOSS) for (int x : new int[] {-10, 10}) for (int z : new int[] {-10, 10}) set(x, 0, z, theme.light());
        // the ways in and out; the first hall has no door behind, the last one no door in front
        if (!first) door(-WALL, Blocks.AIR);
        if (last) return;
        door(WALL, Blocks.IRON_BARS);
        for (int x = WALL + 1; x < WALL + PASSAGE; x++) {
            for (int z = -2; z <= 2; z++) {
                for (int y = 0; y <= 5; y++) {
                    boolean edge = Math.abs(z) == 2 || y == 0 || y == 5;
                    set(x, y, z, !edge ? Blocks.AIR : y == 5 && z == 0 && x % 3 == 0 ? theme.light() : y == 0 ? theme.floor() : theme.wall());
                }
            }
        }
    }

    /** Along the walls, out of the way. */
    void jars(RandomSource random) {
        for (int i = 4 + random.nextInt(5); i > 0; i--) {
            int along = random.nextInt(2 * HALF - 5) - HALF + 3, side = (random.nextBoolean() ? 1 : -1) * (HALF - random.nextInt(2));
            BlockPos place = random.nextBoolean() && Math.abs(along) > 3 ? floor.offset(side, 1, along) : floor.offset(along, 1, side);
            if (level.getBlockState(place).isAir()) level.setBlock(place, DecorBlocks.get(theme.jar()).defaultBlockState().setValue(JarBlock.SHAPE, 1 + random.nextInt(6)), 18);
        }
    }

    private Block block(RandomSource random, int x, int y, int z, boolean wall) {
        int ax = Math.abs(x), az = Math.abs(z), far = Math.max(ax, az);
        if (y == 0) {
            if (wall) return theme.wall();
            if (far == 5 || far == HALF) return theme.trim();
            return random.nextInt(4) == 0 ? theme.worn() : theme.floor();
        }
        if (y == HEIGHT) return ax % 6 == 0 && az % 6 == 0 && !wall ? theme.light() : theme.wall();
        if (!wall) return Blocks.AIR;
        int along = ax == WALL ? az : ax;
        if (ax == az || along % 6 == 3) return theme.pillar();
        if (y == 4 && along % 6 == 0 && along > 0) return theme.light();
        return y == 1 || y == HEIGHT - 1 ? theme.trim() : theme.wall();
    }

    private void pillar(int x, int z) {
        for (int y = 1; y < HEIGHT; y++) set(x, y, z, y == 3 ? theme.light() : theme.pillar());
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (i != 0 || j != 0) set(x + i, HEIGHT - 1, z + j, theme.trim());
    }

    /** Three wide and four high. */
    private void door(int x, Block block) {
        for (int z = -1; z <= 1; z++) {
            for (int y = 1; y <= 4; y++) {
                BlockState state = block.defaultBlockState();
                if (block == Blocks.IRON_BARS) state = state.setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true);
                level.setBlock(floor.offset(x, y, z), state, 18);
            }
        }
    }

    void openFront() {
        door(WALL, Blocks.AIR);
    }

    void closeBehind() {
        door(-WALL, Blocks.IRON_BARS);
    }

    private void set(int x, int y, int z, Block block) {
        level.setBlock(floor.offset(x, y, z), block.defaultBlockState(), 18);
    }

    AABB inside() {
        return new AABB(floor.offset(-HALF, 1, -HALF), floor.offset(HALF + 1, HEIGHT, HALF + 1));
    }

    /** Where a player comes in or gets up again. */
    Vec3 entrance() {
        return Vec3.atBottomCenterOf(floor.offset(-HALF + 1, 1, 0));
    }

    Vec3 middle() {
        return Vec3.atBottomCenterOf(floor.above());
    }
}
