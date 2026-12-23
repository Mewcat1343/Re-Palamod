package net.mew.repalamod.entity;

import net.mew.repalamod.init.RepalamodModEntities;
import net.mew.repalamod.init.RepalamodModItems;
import net.mew.repalamod.item.DynamiteItem;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class DynamiteEntity extends ThrowableItemProjectile {

    public DynamiteEntity(EntityType<? extends DynamiteEntity> type, Level level) {
        super(type, level);
    }

    public DynamiteEntity(Level level, LivingEntity shooter, ItemStack thrown) {
        super(RepalamodModEntities.DYNAMITE.get(), shooter, level);
        ItemStack single = thrown.copy();
        single.setCount(1);
        this.setItem(single);
    }

    @Override
    protected Item getDefaultItem() {
        return RepalamodModItems.DYNAMITE.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.2D, getZ(), 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level().isClientSide || !(level() instanceof ServerLevel serverLevel)) {
            return;
        }

        float power = DynamiteItem.TNT_POWER / 2.0F;
        double extraKnockback = 0.0D;
        if (getItem().getItem() instanceof DynamiteItem dynamite) {
            power = dynamite.getPower();
            extraKnockback = dynamite.getExtraKnockback();
        }

        double x = getX(), y = getY(), z = getZ();
        serverLevel.explode(this, x, y, z, power, Level.ExplosionInteraction.TNT);

        if (extraKnockback > 0.0D) {
            applyExtraKnockback(serverLevel, x, y, z, power * 2.0F, extraKnockback);
        }
        discard();
    }

    private void applyExtraKnockback(ServerLevel level, double x, double y, double z, float radius, double multiplier) {
        AABB box = new AABB(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius);
        for (Entity target : level.getEntities(this, box)) {
            if (target instanceof Player p && (p.isSpectator() || p.getAbilities().flying)) {
                continue;
            }
            Vec3 offset = target.position().add(0.0D, target.getBbHeight() / 2.0D, 0.0D).subtract(x, y, z);
            double distance = offset.length();
            if (distance > radius || distance < 1.0E-4D) {
                continue;
            }
            double strength = (1.0D - distance / radius) * multiplier;
            target.setDeltaMovement(target.getDeltaMovement().add(offset.normalize().scale(strength)));
            target.hurtMarked = true;
        }
    }
}