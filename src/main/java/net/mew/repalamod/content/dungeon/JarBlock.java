package net.mew.repalamod.content.dungeon;

import net.mew.repalamod.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.util.ForgeSoundType;

/** Breaks at the first blow. Those of the dungeons hide shards, a little care or nothing. */
public class JarBlock extends Block {
    public static final IntegerProperty SHAPE = IntegerProperty.create("shape", 1, 6);
    private static final VoxelShape TALL = box(1, 0, 1, 15, 16, 15), SMALL = box(3, 0, 3, 13, 12, 13);

    public JarBlock() {
        super(Properties.of().instabreak().noOcclusion().pushReaction(PushReaction.DESTROY)
                .sound(new ForgeSoundType(1.0F, 1.0F, ModSounds.JAR_BREAK, () -> SoundEvents.DECORATED_POT_STEP, () -> SoundEvents.DECORATED_POT_PLACE, () -> SoundEvents.DECORATED_POT_HIT, () -> SoundEvents.DECORATED_POT_FALL)));
        registerDefaultState(defaultBlockState().setValue(SHAPE, 1));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(SHAPE, 1 + context.getLevel().random.nextInt(6));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SHAPE) == 1 ? TALL : SMALL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SHAPE);
    }
}
