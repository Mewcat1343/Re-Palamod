package net.mew.repalamod.content.corruption;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Its arrows wither for a moment. */
public class CorruptedSkeleton extends Skeleton implements CorruptedMonster {
    public CorruptedSkeleton(EntityType<? extends CorruptedSkeleton> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder attributes() {
        return createAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.MOVEMENT_SPEED, 0.27D);
    }

    @Override
    protected AbstractArrow getArrow(ItemStack ammunition, float power) {
        AbstractArrow arrow = super.getArrow(ammunition, power);
        if (arrow instanceof Arrow tipped) tipped.addEffect(new MobEffectInstance(MobEffects.WITHER, 60));
        return arrow;
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    /** Neither powder snow nor anything else makes it a stray. */
    @Override
    public boolean isFreezeConverting() {
        return false;
    }

    @Override
    protected void doFreezeConversion() {}
}
