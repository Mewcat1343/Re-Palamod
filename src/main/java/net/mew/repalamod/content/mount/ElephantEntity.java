package net.mew.repalamod.content.mount;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/** Calm until someone hurts it or one of its herd. Seven hearts go at each blow, through a whole armour of paladium. */
public class ElephantEntity extends Animal {
    private static final float THROUGH = 14.0F, ARMOR = 20.0F, TOUGHNESS = 10.4F;
    private static final Ingredient FOOD = Ingredient.of(Items.SUGAR_CANE, Items.MELON_SLICE);
    /** What the armour of paladium turns into seven hearts. */
    public static final float DAMAGE = damage();
    private int blow = -100;

    public ElephantEntity(EntityType<? extends ElephantEntity> type, Level level) {
        super(type, level);
        setMaxUpStep(1.0F);
        xpReward = 12;
    }

    private static float damage() {
        float damage = THROUGH;
        while (CombatRules.getDamageAfterAbsorb(damage, ARMOR, TOUGHNESS) < THROUGH) damage += 0.05F;
        return damage;
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 100.0D).add(Attributes.MOVEMENT_SPEED, 0.2D).add(Attributes.ATTACK_DAMAGE, DAMAGE)
                .add(Attributes.ATTACK_KNOCKBACK, 2.0D).add(Attributes.KNOCKBACK_RESISTANCE, 1.0D).add(Attributes.ARMOR, 6.0D).add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    public static boolean canSpawn(EntityType<ElephantEntity> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return Profiles.server().is(Toggle.MOUNTS) && checkAnimalSpawnRules(type, level, reason, pos, random);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.7D, true));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0D));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1D, FOOD, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.2D));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9D));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return !isBaby() && super.canUse();
            }
        }.setAlertOthers());
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        level().broadcastEntityEvent(this, (byte) 4);
        playSound(ModSounds.ELEPHANT_TRUMPET.get(), 1.0F, 1.2F);
        boolean hurt = super.doHurtTarget(target);
        if (hurt && target instanceof LivingEntity) target.push(0, 0.35D, 0);
        return hurt;
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == 4) blow = tickCount;
        else super.handleEntityEvent(event);
    }

    /** Tick of its last blow, for its model. */
    public int blow() {
        return blow;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return FOOD.test(stack);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return ModEntities.ELEPHANT.get().create(level);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.ELEPHANT_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.ELEPHANT_TRUMPET.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.ELEPHANT_AMBIENT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.RAVAGER_STEP, 0.15F, 0.9F);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 320;
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch();
    }
}
