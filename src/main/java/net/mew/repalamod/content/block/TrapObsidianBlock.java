package net.mew.repalamod.content.block;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Consumer;

/** Obsidian that hurts whoever walks on it, or explodes when a player mines it. */
public class TrapObsidianBlock extends Block {
    private final Consumer<LivingEntity> onStep;
    private final float explosionPower;

    private TrapObsidianBlock(Properties properties, Consumer<LivingEntity> onStep, float explosionPower) {
        super(properties);
        this.onStep = onStep;
        this.explosionPower = explosionPower;
    }

    public static TrapObsidianBlock spikes(Properties properties, float damage) {
        return new TrapObsidianBlock(properties, entity -> entity.hurt(entity.damageSources().cactus(), damage), 0);
    }

    public static TrapObsidianBlock poison(Properties properties) {
        return new TrapObsidianBlock(properties, entity -> renew(entity, new MobEffectInstance(MobEffects.POISON, 100)), 0);
    }

    public static TrapObsidianBlock wither(Properties properties) {
        return new TrapObsidianBlock(properties, entity -> renew(entity, new MobEffectInstance(MobEffects.WITHER, 80)), 0);
    }

    public static TrapObsidianBlock fire(Properties properties) {
        return new TrapObsidianBlock(properties, entity -> entity.setSecondsOnFire(3), 0);
    }

    public static TrapObsidianBlock acid(Properties properties) {
        return new TrapObsidianBlock(properties, entity -> entity.hurt(entity.damageSources().magic(), 1.0F), 0);
    }

    public static TrapObsidianBlock explosive(Properties properties, float power) {
        return new TrapObsidianBlock(properties, entity -> {}, power);
    }

    /** Poison and wither only hurt at intervals: renewing them at every step would keep them from ever hurting. */
    private static void renew(LivingEntity entity, MobEffectInstance effect) {
        MobEffectInstance current = entity.getEffect(effect.getEffect());
        if (current == null || current.getDuration() < 20) entity.addEffect(effect);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity living && Profiles.server().is(Toggle.TRAP_OBSIDIANS)) onStep.accept(living);
        super.stepOn(level, pos, state, entity);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, net.minecraft.world.level.block.entity.BlockEntity blockEntity, net.minecraft.world.item.ItemStack tool) {
        if (explosionPower > 0 && !level.isClientSide && Profiles.server().is(Toggle.TRAP_OBSIDIANS)) {
            player.awardStat(net.minecraft.stats.Stats.BLOCK_MINED.get(this));
            level.explode(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    explosionPower * (float) Profiles.server().get(Rate.EXPLOSION_POWER), Level.ExplosionInteraction.TNT);
            return;
        }
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
    }
}
