package net.mew.repalamod.content.bedrock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A block entity that does nothing else than being {@link Shown}. */
public abstract class ShownEntity extends BlockEntity implements Shown {
    protected ShownEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }
}
