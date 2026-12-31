package net.mew.repalamod.content.spear;

import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import org.jetbrains.annotations.Nullable;

/** A thrown spear. It wounds once, falls, and waits to be picked up. */
public class SpearEntity extends AbstractArrow {
    private static final EntityDataAccessor<ItemStack> SPEAR = SynchedEntityData.defineId(SpearEntity.class, EntityDataSerializers.ITEM_STACK);
    private boolean spent;

    public SpearEntity(EntityType<? extends SpearEntity> type, Level level) {
        super(type, level);
    }

    SpearEntity(Level level, LivingEntity thrower, ItemStack spear) {
        super(ModEntities.SPEAR.get(), thrower, level);
        entityData.set(SPEAR, spear.copyWithCount(1));
        pickup = Pickup.ALLOWED;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SPEAR, ItemStack.EMPTY);
    }

    public ItemStack spear() {
        return entityData.get(SPEAR);
    }

    @Override
    protected ItemStack getPickupItem() {
        ItemStack spear = spear();
        return spear.isEmpty() ? new ItemStack(ModItems.IRON_SPEAR.get()) : spear.copy();
    }

    @Override
    public void tick() {
        if (inGroundTime > 4) spent = true;
        super.tick();
    }

    @Nullable
    @Override
    protected EntityHitResult findHitEntity(Vec3 from, Vec3 to) {
        return spent ? null : super.findHitEntity(from, to);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        Entity target = hit.getEntity(), owner = getOwner();
        double damage = spear().getItem() instanceof SpearItem spear ? spear.thrownDamage() : 6.0D;
        if (target instanceof LivingEntity living) damage += EnchantmentHelper.getDamageBonus(spear(), living.getMobType());
        spent = true;
        DamageSource source = damageSources().trident(this, owner == null ? this : owner);
        if (target.hurt(source, (float) damage)) {
            if (target.getType() == EntityType.ENDERMAN) return;
            if (target instanceof LivingEntity living) {
                int fire = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FIRE_ASPECT, spear());
                if (fire > 0) living.setSecondsOnFire(4 * fire);
                if (owner instanceof LivingEntity thrower) {
                    EnchantmentHelper.doPostHurtEffects(living, thrower);
                    EnchantmentHelper.doPostDamageEffects(thrower, living);
                }
                doPostHurtEffects(living);
            }
        }
        setDeltaMovement(getDeltaMovement().multiply(-0.01D, -0.1D, -0.01D));
        playSound(SoundEvents.TRIDENT_HIT, 1.0F, 1.0F);
    }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.TRIDENT_HIT_GROUND;
    }

    /** Only arrows are swept away after a minute. */
    @Override
    public void tickDespawn() {
        if (pickup != Pickup.ALLOWED) super.tickDespawn();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Spear", spear().save(new CompoundTag()));
        tag.putBoolean("Spent", spent);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(SPEAR, ItemStack.of(tag.getCompound("Spear")));
        spent = tag.getBoolean("Spent");
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
