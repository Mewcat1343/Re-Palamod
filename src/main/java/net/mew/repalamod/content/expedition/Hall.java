package net.mew.repalamod.content.expedition;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.dungeon.JarBlock;
import net.mew.repalamod.registry.DecorBlocks;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The building of a dungeon: one great hall with the pedestal in its middle, two or three chests along the walls, and doors that close on
 * those who accept. {@code floor} is the middle block of its ground. The same place always gives the same blocks, so that it can be mended.
 */
public record Hall(BlockPos floor, BossKind kind, int size) {
    private static final int FOUNDATION = 10, DOOR = 4;

    /** From the middle to the last block of the floor. */
    public int half() {
        return 10 + 2 * size;
    }

    private int wall() {
        return half() + 1;
    }

    /** From the middle to the last step in front of a door. Never more than 22: the land around is not there yet. */
    public int reach() {
        return wall() + 3;
    }

    private int height() {
        return 8 + size;
    }

    /** The roof rises in steps towards the middle. */
    private int roof(int x, int z) {
        return height() + Math.min(4, (wall() - Math.max(Math.abs(x), Math.abs(z))) / 3);
    }

    private RoomTheme theme() {
        return RoomTheme.of(kind);
    }

    private Direction[] doors() {
        return size < 3 ? new Direction[] {Direction.SOUTH, Direction.NORTH} : new Direction[] {Direction.SOUTH, Direction.NORTH, Direction.EAST, Direction.WEST};
    }

    public BlockPos hub() {
        return floor.above();
    }

    /** The chests, with the way they look. */
    public Map<BlockPos, Direction> chests() {
        Map<BlockPos, Direction> chests = new LinkedHashMap<>();
        // one step from the wall: the lid needs the room
        int half = half(), out = half - 1;
        chests.put(floor.offset(out, 1, -half / 2), Direction.WEST);
        chests.put(floor.offset(-out, 1, half / 2), Direction.EAST);
        if (size >= 3) chests.put(floor.offset(half / 2, 1, out), Direction.NORTH);
        return chests;
    }

    public AABB inside() {
        int half = half();
        return new AABB(floor.offset(-half, 1, -half), floor.offset(half + 1, height() + 4, half + 1));
    }

    /** The hall with its walls, its ground and its roof. */
    boolean holds(BlockPos pos) {
        return Math.abs(pos.getX() - floor.getX()) <= wall() + 1 && Math.abs(pos.getZ() - floor.getZ()) <= wall() + 1 && pos.getY() >= floor.getY() - 1 && pos.getY() <= floor.getY() + height() + 5;
    }

    /** Where a player gets up again, their back to the southern door. */
    Vec3 entrance() {
        return Vec3.atBottomCenterOf(floor.offset(0, 1, half() - 2));
    }

    /** Where the guardian and the merchant stand: behind the pedestal. */
    Vec3 stage() {
        return Vec3.atBottomCenterOf(floor.offset(0, 1, -6));
    }

    /** The middle of the ground kept free for the puzzles. */
    BlockPos board() {
        return floor.south(6);
    }

    /** In front of the southern door, on whatever is there. */
    Vec3 outside(Level level) {
        BlockPos.MutableBlockPos pos = floor.offset(0, 0, reach() + 1).mutable();
        for (int y = -3; y < 12; y++) {
            pos.setY(floor.getY() + y);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.isEmptyBlock(pos.above()) && level.isEmptyBlock(pos.above(2))) return Vec3.atBottomCenterOf(pos.above());
        }
        return Vec3.atBottomCenterOf(floor.offset(0, 1, wall() + 1));
    }

    // --- The plan ----------------------------------------------------------------------------------------------------

    /** Every block between the walls, the empty ones included. */
    private Map<BlockPos, BlockState> plan() {
        Map<BlockPos, BlockState> plan = new HashMap<>();
        RandomSource random = RandomSource.create(floor.asLong());
        RoomTheme theme = theme();
        int wall = wall(), half = half(), height = height();
        for (int x = -wall; x <= wall; x++) {
            for (int z = -wall; z <= wall; z++) {
                int ax = Math.abs(x), az = Math.abs(z), far = Math.max(ax, az), near = Math.min(ax, az), roof = roof(x, z);
                boolean edge = far == half || far == 3;
                put(plan, x, 0, z, far == wall ? theme.wall() : far == 0 || far == 9 && near % 9 == 0 ? theme.light() : edge ? theme.trim() : random.nextInt(4) == 0 ? theme.worn() : theme.floor());
                for (int y = 1; y < roof; y++) put(plan, x, y, z, far == wall ? side(theme, near, y, height) : Blocks.AIR);
                put(plan, x, roof, z, near % 5 == 0 && far % 5 == 0 && far < wall ? theme.light() : (wall - far) % 3 == 0 ? theme.trim() : theme.wall());
            }
        }
        int pillar = half - 5;
        for (int x : new int[] {-pillar, pillar}) for (int z : new int[] {-pillar, pillar}) pillar(plan, x, z);
        if (size >= 3) for (int far : new int[] {-pillar, pillar}) for (int side : new int[] {-4, 4}) {
            pillar(plan, far, side);
            pillar(plan, side, far);
        }
        Block lantern = kind == BossKind.NIMBRIA || kind == BossKind.TALIKUS ? Blocks.LANTERN : Blocks.SOUL_LANTERN;
        int[] lamps = size < 3 ? new int[] {-half / 2, 0, half / 2} : new int[] {-half + 3, -5, 0, 5, half - 3};
        for (int x : lamps) {
            for (int z : lamps) {
                if (x == 0 && z == 0) continue;
                int roof = roof(x, z);
                for (int y = 1; y <= 2; y++) plan.put(floor.offset(x, roof - y, z), Blocks.CHAIN.defaultBlockState());
                plan.put(floor.offset(x, roof - 3, z), lantern.defaultBlockState().setValue(LanternBlock.HANGING, true));
            }
        }
        for (Direction side : doors()) {
            for (int i = -2; i <= 2; i++) {
                BlockPos foot = floor.relative(side, wall).relative(side.getClockWise(), i);
                for (int y = 1; y <= DOOR; y++) plan.put(foot.above(y), (Math.abs(i) == 2 ? theme.pillar() : Blocks.AIR).defaultBlockState());
                plan.put(foot.above(DOOR + 1), (i == 0 ? theme.light() : theme.trim()).defaultBlockState());
            }
            for (int i : new int[] {-4, 4}) plan.put(floor.relative(side, half).relative(side.getClockWise(), i).above(5), theme.banner().defaultBlockState().setValue(WallBannerBlock.FACING, side.getOpposite()));
        }
        for (int corner = 0; corner < 4; corner++) {
            int sx = corner % 2 == 0 ? 1 : -1, sz = corner < 2 ? 1 : -1;
            String[] layers = HallDecor.corner(kind, corner);
            for (int y = 0; y < layers.length; y++) {
                for (int i = 0; i < HallDecor.WIDE * HallDecor.WIDE; i++) {
                    char letter = layers[y].charAt(i / HallDecor.WIDE * (HallDecor.WIDE + 1) + i % HallDecor.WIDE);
                    if (letter != '.') plan.put(floor.offset(sx * (half - i % HallDecor.WIDE), y + 1, sz * (half - i / HallDecor.WIDE)), HallDecor.state(kind, letter, sx > 0 ? Direction.WEST : Direction.EAST));
                }
            }
        }
        chests().forEach((pos, look) -> {
            plan.put(pos, DungeonChestBlock.of(kind, look));
            plan.put(pos.relative(look.getOpposite(), 2).above(3), theme.light().defaultBlockState());
        });
        plan.put(hub(), ExpeditionGateBlock.of(kind, size));
        return plan;
    }

    private void put(Map<BlockPos, BlockState> plan, int x, int y, int z, Block block) {
        plan.put(floor.offset(x, y, z), HallDecor.persistent(block.defaultBlockState()));
    }

    private static Block side(RoomTheme theme, int along, int y, int height) {
        if (along % 6 == 3 || along == 0) return along == 0 && y > DOOR + 1 && y < height - 1 ? theme.trim() : theme.pillar();
        if (y == 4 && along % 6 == 0) return theme.light();
        return y == 1 || y == height - 1 ? theme.trim() : theme.wall();
    }

    private void pillar(Map<BlockPos, BlockState> plan, int x, int z) {
        RoomTheme theme = theme();
        int roof = roof(x, z);
        for (int y = 1; y < roof; y++) put(plan, x, y, z, y == 1 ? theme.trim() : y == 4 ? theme.light() : theme.pillar());
        for (Direction side : Direction.Plane.HORIZONTAL) plan.put(floor.offset(x, roof(x, z) - 1, z).relative(side), theme.stairs().defaultBlockState().setValue(StairBlock.FACING, side.getOpposite()).setValue(StairBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
    }

    // --- The building ------------------------------------------------------------------------------------------------

    /** On new land: the hall, what carries it and what surrounds it. */
    public void build(WorldGenLevel level) {
        RoomTheme theme = theme();
        int wall = wall(), height = height();
        for (int x = -wall - 1; x <= wall + 1; x++) {
            for (int z = -wall - 1; z <= wall + 1; z++) {
                for (int y = 1; y <= height + 5; y++) set(level, floor.offset(x, y, z), Blocks.AIR.defaultBlockState());
                if (Math.max(Math.abs(x), Math.abs(z)) <= wall) foot(level, floor.offset(x, 0, z), theme.wall());
            }
        }
        plan().forEach((pos, state) -> {
            if (!state.isAir()) set(level, pos, state);
        });
        for (Direction side : Direction.Plane.HORIZONTAL) {
            // a buttress for each pillar of the walls
            for (int i = 3; i < wall; i += 6) for (int turn : new int[] {-1, 1}) {
                BlockPos foot = floor.relative(side, wall + 1).relative(side.getClockWise(), i * turn);
                foot(level, foot, theme.pillar());
                for (int y = 0; y < height - 2; y++) set(level, foot.above(y), theme.pillar().defaultBlockState());
                set(level, foot.above(height - 2), theme.stairs().defaultBlockState().setValue(StairBlock.FACING, side.getOpposite()));
            }
        }
        for (int sx : new int[] {-1, 1}) {
            for (int sz : new int[] {-1, 1}) {
                for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) {
                    BlockPos foot = floor.offset(sx * (wall + x), 0, sz * (wall + z));
                    foot(level, foot, theme.pillar());
                    for (int y = 0; y <= height + 2; y++) set(level, foot.above(y), (y == height + 2 ? theme.trim() : theme.pillar()).defaultBlockState());
                }
                set(level, floor.offset(sx * wall, height + 3, sz * wall), theme.light().defaultBlockState());
            }
        }
        for (Direction side : doors()) {
            Direction along = side.getClockWise();
            for (int i = -2; i <= 2; i++) {
                for (int out = 1; out <= 3; out++) {
                    BlockPos step = floor.relative(side, wall + out).relative(along, i);
                    foot(level, step, theme.wall());
                    set(level, step, out == 3 ? theme.stairs().defaultBlockState().setValue(StairBlock.FACING, side.getOpposite()) : theme.trim().defaultBlockState());
                    for (int y = 1; y <= 5; y++) set(level, step.above(y), Blocks.AIR.defaultBlockState());
                }
                BlockPos porch = floor.relative(side, wall + 1).relative(along, i);
                if (Math.abs(i) == 2) for (int y = 1; y <= DOOR; y++) set(level, porch.above(y), theme.pillar().defaultBlockState());
                set(level, porch.above(DOOR + 1), theme.trim().defaultBlockState());
                if (Math.abs(i) == 2) set(level, porch.above(DOOR + 2), theme.light().defaultBlockState());
            }
        }
    }

    /** Down to the ground, however deep. */
    private static void foot(WorldGenLevel level, BlockPos pos, Block block) {
        for (int y = 1; y <= FOUNDATION; y++) {
            BlockPos under = pos.below(y);
            if (y > 1 && level.getBlockState(under).isSolidRender(level, under)) return;
            set(level, under, block.defaultBlockState());
        }
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
    }

    /** False where only the pedestal is left, or an entrance of a former version. */
    boolean stands(Level level) {
        int there = 0;
        for (int x : new int[] {-wall(), wall()}) for (int z : new int[] {-wall(), wall()}) for (int y = 2; y < 6; y++) if (level.getBlockState(floor.offset(x, y, z)).is(theme().pillar())) there++;
        return there >= 6;
    }

    /** Before the doors close: no hole in the walls, and nothing of a player between them. */
    void mend(ServerLevel level) {
        plan().forEach((pos, state) -> {
            BlockState there = level.getBlockState(pos);
            if (there.is(state.getBlock()) || there.isAir() && state.isAir()) return;
            if (there.hasBlockEntity() || state.isAir() && !(there.getBlock() instanceof JarBlock)) level.destroyBlock(pos, true);
            level.setBlock(pos, state, 18);
        });
    }

    // --- The doors, the chests and the jars --------------------------------------------------------------------------

    /** One row of the bars of every door, from 1 at the bottom to 4. */
    void bars(ServerLevel level, int row, boolean shut) {
        for (Direction side : doors()) {
            for (int i = -1; i <= 1; i++) {
                BlockPos pos = floor.relative(side, wall()).relative(side.getClockWise(), i).above(row);
                level.setBlock(pos, (shut ? ModBlocks.DUNGEON_BARS.get() : Blocks.AIR).defaultBlockState(), 18);
                if (shut && row == 1) level.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, pos.getX() + 0.5D, pos.getY() + 0.1D, pos.getZ() + 0.5D, 4, 0.3D, 0.05D, 0.3D, 0.02D);
            }
            BlockPos door = floor.relative(side, wall()).above(2);
            level.playSound(null, door, shut && row > 1 ? SoundEvents.CHAIN_FALL : shut ? SoundEvents.ANVIL_LAND : SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 1.5F, shut && row == 1 ? 0.5F : 0.7F);
        }
    }

    static final int ROWS = DOOR;

    void openAll(ServerLevel level) {
        for (int row = 1; row <= ROWS; row++) bars(level, row, false);
    }

    boolean isShut(Level level) {
        return level.getBlockState(floor.relative(Direction.SOUTH, wall()).above()).is(ModBlocks.DUNGEON_BARS.get());
    }

    void lock(ServerLevel level, boolean locked) {
        for (BlockPos pos : chests().keySet()) {
            BlockState state = level.getBlockState(pos);
            if (state.is(ModBlocks.DUNGEON_CHEST.get())) level.setBlock(pos, state.setValue(DungeonChestBlock.LOCKED, locked), 18);
        }
    }

    /** Along the walls, out of the way. */
    void jars(ServerLevel level, RandomSource random) {
        int half = half();
        for (int i = 4 + size + random.nextInt(5); i > 0; i--) {
            int along = random.nextInt(half - 7) + 3, side = (random.nextBoolean() ? 1 : -1) * (half - random.nextInt(2));
            if (random.nextBoolean()) along = -along;
            BlockPos place = random.nextBoolean() ? floor.offset(side, 1, along) : floor.offset(along, 1, side);
            if (level.isEmptyBlock(place) && chests().keySet().stream().noneMatch(chest -> chest.distManhattan(place) < 3)) level.setBlock(place, DecorBlocks.get(theme().jar()).defaultBlockState().setValue(JarBlock.SHAPE, 1 + random.nextInt(6)), 18);
        }
    }
}
