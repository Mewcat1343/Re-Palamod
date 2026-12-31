package net.mew.repalamod.content.block;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Throws whoever steps on it into the air, about six blocks high, and softens the landing. Sneak to walk over it. */
public class SlimepadBlock extends HalfTransparentBlock {
    private static final VoxelShape SHAPE = box(1.5D, 0, 1.5D, 14.5D, 9, 14.5D);
    private static final double PUSH = 1.05D;

    public SlimepadBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Movement belongs to the client for players and to the server for the rest: both sides run this. */
    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!entity.isSteppingCarefully()) {
            Vec3 motion = entity.getDeltaMovement();
            entity.setDeltaMovement(motion.x, PUSH, motion.z);
            if (!level.isClientSide) level.playSound(null, pos, SoundEvents.SLIME_BLOCK_FALL, SoundSource.BLOCKS, 0.8F, 1.3F);
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
        entity.causeFallDamage(distance, 0.0F, level.damageSources().fall());
    }
}
