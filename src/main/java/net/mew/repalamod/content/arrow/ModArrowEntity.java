package net.mew.repalamod.content.arrow;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.core.Position;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ModArrowEntity extends AbstractArrow {
    private ItemStack arrow = new ItemStack(Items.ARROW);

    public ModArrowEntity(EntityType<? extends ModArrowEntity> type, Level level) {
        super(type, level);
    }

    ModArrowEntity(Level level, LivingEntity shooter, ItemStack stack) {
        super(ModEntities.ARROW.get(), shooter, level);
        arrow = stack.copyWithCount(1);
    }

    /** Out of a dispenser: nobody shot it. */
    public ModArrowEntity(Level level, Position place, ItemStack stack) {
        super(ModEntities.ARROW.get(), place.x(), place.y(), place.z(), level);
        arrow = stack.copyWithCount(1);
    }

    @Override
    protected ItemStack getPickupItem() {
        return arrow.copy();
    }

    @Override
    protected void doPostHurtEffects(LivingEntity target) {
        if (!level().isClientSide && arrow.getItem() instanceof ModArrowItem item && Profiles.server().is(Toggle.SPECIAL_ARROWS)) item.hit(this, target);
    }

    /** The shooter and the target trade places. Both must be able to: no riding, same world. */
    public void swapWithOwner(LivingEntity target) {
        Entity owner = getOwner();
        if (!(owner instanceof LivingEntity) || owner == target || !owner.isAlive() || !target.isAlive() || owner.level() != target.level()) return;
        owner.stopRiding();
        target.stopRiding();
        Vec3 from = owner.position(), to = target.position();
        owner.teleportTo(to.x, to.y, to.z);
        target.teleportTo(from.x, from.y, from.z);
        owner.resetFallDistance();
        target.resetFallDistance();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Arrow", arrow.save(new CompoundTag()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ItemStack saved = ItemStack.of(tag.getCompound("Arrow"));
        if (!saved.isEmpty()) arrow = saved;
    }
}
