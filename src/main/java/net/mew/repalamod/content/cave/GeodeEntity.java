package net.mew.repalamod.content.cave;

import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/** An opened geode on its way: it breaks on what it meets. */
public class GeodeEntity extends ThrowableItemProjectile {
    public GeodeEntity(EntityType<? extends GeodeEntity> type, Level level) {
        super(type, level);
    }

    GeodeEntity(Level level, LivingEntity thrower) {
        super(ModEntities.GEODE.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.OPENED_COMMON_GEODE.get();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        // a little before the wall, or the prizes would be stuck in it
        if (getItem().getItem() instanceof GeodeItem geode) geode.shatter(level, result.getLocation().subtract(getDeltaMovement().normalize().scale(0.3D)), getItem(), getOwner());
        discard();
    }
}
