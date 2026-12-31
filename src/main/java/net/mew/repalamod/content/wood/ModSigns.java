package net.mew.repalamod.content.wood;

import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;

import org.jetbrains.annotations.Nullable;

/** The vanilla signs with a block entity of our own: the vanilla type only accepts the vanilla blocks. */
public final class ModSigns {
    private ModSigns() {}

    public static class Entity extends SignBlockEntity {
        public Entity(BlockPos pos, BlockState state) {
            super(MachineRegistry.SIGN.get(), pos, state);
        }
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> BlockEntityTicker<T> ticker(BlockEntityType<T> type) {
        return type == MachineRegistry.SIGN.get() ? (BlockEntityTicker<T>) (BlockEntityTicker<Entity>) SignBlockEntity::tick : null;
    }

    public static class Standing extends StandingSignBlock {
        public Standing(Properties properties, WoodType type) {
            super(properties, type);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new Entity(pos, state);
        }

        @Nullable
        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return ticker(type);
        }
    }

    public static class Wall extends WallSignBlock {
        public Wall(Properties properties, WoodType type) {
            super(properties, type);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new Entity(pos, state);
        }

        @Nullable
        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return ticker(type);
        }
    }
}
