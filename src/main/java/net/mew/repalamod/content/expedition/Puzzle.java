package net.mew.repalamod.content.expedition;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** What keeps the door of a puzzle room closed. */
abstract class Puzzle {
    enum Answer { NOTHING, GOOD, WRONG, SOLVED }

    protected final ServerLevel level;
    protected final BlockPos floor;

    Puzzle(ServerLevel level, BlockPos floor) {
        this.level = level;
        this.floor = floor;
    }

    static Puzzle draw(ServerLevel level, BlockPos floor, RandomSource random, int difficulty) {
        return random.nextBoolean() ? new Lamps(level, floor, random, difficulty) : new Tones(level, floor, random, difficulty);
    }

    abstract String id();

    abstract Answer click(BlockPos pos);

    void tick() {}

    /** Takes its blocks away. */
    abstract void clear();

    protected void put(BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 18); // no word to the neighbours: a lamp without power would go out
    }

    protected void sound(BlockPos pos, SoundEvent sound, float pitch) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.5F, pitch);
    }

    /** Nine lamps. A click turns one over, with those beside it; all must shine. */
    static final class Lamps extends Puzzle {
        private final boolean[] lit = new boolean[9];

        Lamps(ServerLevel level, BlockPos floor, RandomSource random, int difficulty) {
            super(level, floor);
            Arrays.fill(lit, true);
            // backwards from the solution: there is always one
            List<Integer> places = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5, 6, 7, 8));
            Collections.shuffle(places, new Random(random.nextLong()));
            for (int i = 0; i < 2 + difficulty; i++) turn(places.get(i));
            show();
        }

        BlockPos place(int i) {
            return floor.offset(i % 3 * 2 - 2, 1, i / 3 * 2 - 2);
        }

        boolean lit(int i) {
            return lit[i];
        }

        private void turn(int i) {
            for (int j = 0; j < 9; j++) if (Math.abs(i % 3 - j % 3) + Math.abs(i / 3 - j / 3) <= 1) lit[j] = !lit[j];
        }

        private void show() {
            for (int i = 0; i < 9; i++) put(place(i), Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, lit[i]));
        }

        @Override
        String id() {
            return "lamps";
        }

        @Override
        Answer click(BlockPos pos) {
            for (int i = 0; i < 9; i++) {
                if (!place(i).equals(pos)) continue;
                turn(i);
                show();
                sound(pos, SoundEvents.LEVER_CLICK, lit[i] ? 1.2F : 0.8F);
                for (boolean on : lit) if (!on) return Answer.GOOD;
                return Answer.SOLVED;
            }
            return Answer.NOTHING;
        }

        @Override
        void clear() {
            for (int i = 0; i < 9; i++) put(place(i), Blocks.AIR.defaultBlockState());
        }
    }

    /** Four pillars play a tune, to be played back in the same order. */
    static final class Tones extends Puzzle {
        private static final List<Block> COLORS = List.of(Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.LIME_CONCRETE, Blocks.YELLOW_CONCRETE);
        private static final float[] PITCH = {0.6F, 0.8F, 1.0F, 1.34F};
        private static final int NOTE = 14, SILENCE = 30, PATIENCE = 300;

        private final List<Integer> tune = new ArrayList<>();
        private int step, clock = -SILENCE, dark = -1, darkFor;

        Tones(ServerLevel level, BlockPos floor, RandomSource random, int difficulty) {
            super(level, floor);
            for (int i = 0; i < 3 + difficulty; i++) tune.add(random.nextInt(4));
            for (int i = 0; i < 4; i++) dim(i);
        }

        BlockPos place(int i) {
            return floor.offset(i % 2 * 6 - 3, 1, i / 2 * 6 - 3);
        }

        List<Integer> tune() {
            return tune;
        }

        private void dim(int i) {
            put(place(i), COLORS.get(i).defaultBlockState());
            put(place(i).above(), COLORS.get(i).defaultBlockState());
        }

        private void ring(int i) {
            if (dark >= 0) dim(dark);
            put(place(i).above(), Blocks.SEA_LANTERN.defaultBlockState());
            sound(place(i), SoundEvents.NOTE_BLOCK_BELL.value(), PITCH[i]);
            level.sendParticles(ParticleTypes.NOTE, place(i).getX() + 0.5D, place(i).getY() + 2.4D, place(i).getZ() + 0.5D, 3, 0.3D, 0.1D, 0.3D, 1.0D);
            dark = i;
            darkFor = NOTE - 4;
        }

        @Override
        String id() {
            return "tones";
        }

        private boolean playing() {
            return clock < tune.size() * NOTE;
        }

        @Override
        void tick() {
            if (dark >= 0 && --darkFor <= 0) {
                dim(dark);
                dark = -1;
            }
            clock++;
            if (clock >= 0 && playing() && clock % NOTE == 0) ring(tune.get(clock / NOTE));
            if (clock > tune.size() * NOTE + PATIENCE) replay();
        }

        private void replay() {
            step = 0;
            clock = -SILENCE;
        }

        @Override
        Answer click(BlockPos pos) {
            for (int i = 0; i < 4; i++) {
                if (!place(i).equals(pos) && !place(i).above().equals(pos)) continue;
                if (playing()) return Answer.GOOD; // the tune first
                ring(i);
                clock = tune.size() * NOTE;
                if (tune.get(step) != i) {
                    sound(pos, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 0.5F);
                    replay();
                    return Answer.WRONG;
                }
                return ++step == tune.size() ? Answer.SOLVED : Answer.GOOD;
            }
            return Answer.NOTHING;
        }

        @Override
        void clear() {
            for (int i = 0; i < 4; i++) for (int y = 0; y < 2; y++) put(place(i).above(y), Blocks.AIR.defaultBlockState());
        }
    }
}
