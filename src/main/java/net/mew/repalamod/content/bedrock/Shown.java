package net.mew.repalamod.content.bedrock;

import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** A block entity drawn by a model of Bedrock. */
public interface Shown {
    /** Under assets/repalamod/bedrock and under textures/entity. */
    String model();

    default String texture() {
        return model();
    }

    default String animation() {
        return "idle";
    }

    Level getLevel();

    BlockState getBlockState();

    /** Ticks since the animation began. */
    default float ticks(float partialTick) {
        return getLevel() == null ? 0 : getLevel().getGameTime() % 72000 + partialTick;
    }

    default float yaw() {
        return getBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot() : 180;
    }

    /** A line of text above the block, or empty. */
    default Component label() {
        return CommonComponents.EMPTY;
    }

    /** A model that leaves its block is drawn from further away. */
    default double size() {
        return 1;
    }
}
