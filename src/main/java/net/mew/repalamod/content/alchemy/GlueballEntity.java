package net.mew.repalamod.content.alchemy;

import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;

/** Leaves its puddle where it falls, unless the land of a faction says no. */
public class GlueballEntity extends ThrowableItemProjectile {
    public GlueballEntity(EntityType<? extends GlueballEntity> type, Level level) {
        super(type, level);
    }

    GlueballEntity(Level level, LivingEntity thrower) {
        super(ModEntities.GLUEBALL.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return Glueball.GREEN.item();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level().isClientSide) return;
        BlockPos pos = result instanceof BlockHitResult hit ? hit.getBlockPos().relative(hit.getDirection()) : BlockPos.containing(result.getLocation());
        BlockState puddle = ModBlocks.GLUE.get().defaultBlockState().setValue(GlueBlock.BALL, getItem().getItem() instanceof GlueballItem item ? item.ball : Glueball.GREEN);
        // against a wall, or on somebody, it runs down
        for (int i = 0; i < 2 && !puddle.canSurvive(level(), pos); i++) pos = pos.below();
        if (level().getBlockState(pos).isAir() && puddle.canSurvive(level(), pos) && getOwner() instanceof Player player && level().mayInteract(player, pos)
                && !ForgeEventFactory.onBlockPlace(player, BlockSnapshot.create(level().dimension(), level(), pos), Direction.UP)) level().setBlockAndUpdate(pos, puddle);
        level().playSound(null, blockPosition(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.8F, 1.0F);
        discard();
    }
}
