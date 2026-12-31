package net.mew.repalamod.content.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/** A flower whose suspicious stew effect lasts the given number of ticks. */
public class ModFlowerBlock extends FlowerBlock {
    private final int effectTicks;

    public ModFlowerBlock(Supplier<MobEffect> effect, int effectTicks, Properties properties) {
        super(effect, effectTicks, properties);
        this.effectTicks = effectTicks;
    }

    @Override
    public int getEffectDuration() {
        return effectTicks;
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return 100;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return 60;
    }
}
