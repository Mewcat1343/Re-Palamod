package net.mew.repalamod.content.bedrock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** A block drawn by a model of Paladium Bedrock, with its animations. */
public abstract class ShownEntity extends BlockEntity {
    protected ShownEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Under assets/repalamod/bedrock and under textures/entity. */
    public abstract String model();

    public String texture() {
        return model();
    }

    public String animation() {
        return "idle";
    }

    /** Ticks since the animation began. */
    public float ticks(float partialTick) {
        return level == null ? 0 : level.getGameTime() % 72000 + partialTick;
    }

    public float yaw() {
        return getBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot() : 180;
    }

    /** A line of text above the block, or empty. */
    public net.minecraft.network.chat.Component label() {
        return net.minecraft.network.chat.CommonComponents.EMPTY;
    }

    /** A model that leaves its block is drawn from further away. */
    public double size() {
        return 1;
    }
}
