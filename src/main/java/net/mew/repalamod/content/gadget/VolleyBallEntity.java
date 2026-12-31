package net.mew.repalamod.content.gadget;

import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Bounces, hurts nobody, and flies where the player who hits it is looking. It becomes an item again when it stops. */
public class VolleyBallEntity extends ThrowableItemProjectile {
    private static final double BOUNCE = 0.7D, STILL = 0.12D;
    private static final int LIFE = 1200;

    public VolleyBallEntity(EntityType<? extends VolleyBallEntity> type, Level level) {
        super(type, level);
    }

    public VolleyBallEntity(Level level, LivingEntity thrower) {
        super(ModEntities.VOLLEY_BALL.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.VOLLEY_BALL.get();
    }

    @Override
    protected float getGravity() {
        return 0.025F;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public float getPickRadius() {
        return 0.6F;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && (tickCount > LIFE || onGround())) land();
    }

    private void land() {
        spawnAtLocation(new ItemStack(getDefaultItem()));
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        Vec3 speed = getDeltaMovement();
        Direction.Axis axis = hit.getDirection().getAxis();
        Vec3 bounced = new Vec3(axis == Direction.Axis.X ? -speed.x : speed.x, axis == Direction.Axis.Y ? -speed.y : speed.y, axis == Direction.Axis.Z ? -speed.z : speed.z).scale(BOUNCE);
        // it stays on this side of the face
        Vec3 out = Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.05D);
        setPos(hit.getLocation().add(out).subtract(0.0D, hit.getDirection() == Direction.DOWN ? getBbHeight() : 0.0D, 0.0D));
        setDeltaMovement(bounced);
        hasImpulse = true;
        if (level().isClientSide) return;
        playSound(SoundEvents.SLIME_BLOCK_HIT, 0.8F, 1.5F);
        if (hit.getDirection() == Direction.UP && Math.abs(bounced.y) < STILL) land();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        Vec3 away = position().subtract(hit.getEntity().position().add(0.0D, hit.getEntity().getBbHeight() / 2, 0.0D)).normalize();
        setDeltaMovement(away.scale(Math.max(0.25D, getDeltaMovement().length() * BOUNCE)));
        hasImpulse = true;
    }

    /** One's own hands do not stop it at once. */
    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && (entity != getOwner() || tickCount > 20);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(source.getDirectEntity() instanceof Player player) || level().isClientSide || isRemoved()) return false;
        setOwner(player);
        tickCount = 0;
        setDeltaMovement(player.getLookAngle().scale(player.isSprinting() ? 1.3D : 0.9D).add(0.0D, 0.2D, 0.0D));
        hurtMarked = true;
        playSound(SoundEvents.PLAYER_ATTACK_STRONG, 0.8F, 1.4F);
        return true;
    }
}
