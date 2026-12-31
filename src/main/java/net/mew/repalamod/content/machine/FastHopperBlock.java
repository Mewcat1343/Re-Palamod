package net.mew.repalamod.content.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

/** A hopper four times as fast. */
public class FastHopperBlock extends HopperBlock {
    private static final int STEPS = 4;

    public FastHopperBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, MachineRegistry.FAST_HOPPER.get(), (world, pos, hopperState, hopper) -> {
            for (int i = 0; i < STEPS; i++) HopperBlockEntity.pushItemsTick(world, pos, hopperState, hopper);
        });
    }

    public static class Entity extends HopperBlockEntity {
        public Entity(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        /** The constructor of the vanilla hopper gives its own type to everyone. */
        @Override
        public BlockEntityType<?> getType() {
            return MachineRegistry.FAST_HOPPER.get();
        }

        @Override
        protected Component getDefaultName() {
            return getBlockState().getBlock().getName();
        }
    }
}
