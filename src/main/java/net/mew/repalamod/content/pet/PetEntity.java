package net.mew.repalamod.content.pet;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;

import org.jetbrains.annotations.Nullable;

/**
 * A snail or a crab. A snack tames it; pet experience raises it up to level 10. From level 3 it gives an effect to its
 * owner nearby. The crab fights beside its owner, the snails do not.
 */
public class PetEntity extends TamableAnimal {
    public static final int MAX_LEVEL = 10, GIFT_LEVEL = 3;
    private static final int XP_PER_LEVEL = 100, GIFT_TICKS = 260;
    private static final EntityDataAccessor<Integer> SPECIES = SynchedEntityData.defineId(PetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LEVEL = SynchedEntityData.defineId(PetEntity.class, EntityDataSerializers.INT);
    private int experience;

    public PetEntity(EntityType<? extends PetEntity> type, Level level) {
        super(type, level);
        if (type == ModEntities.CRAB.get()) setSpecies(PetSpecies.CRAB);
    }

    public static AttributeSupplier.Builder attributes(boolean crab) {
        return createMobAttributes().add(Attributes.MAX_HEALTH, crab ? 14.0D : 10.0D).add(Attributes.MOVEMENT_SPEED, crab ? 0.27D : 0.16D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D).add(Attributes.ARMOR, crab ? 2.0D : 6.0D);
    }

    public static boolean canSpawn(EntityType<PetEntity> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return Profiles.server().is(Toggle.PETS) && checkAnimalSpawnRules(type, level, reason, pos, random);
    }

    public PetSpecies species() {
        return PetSpecies.byIndex(entityData.get(SPECIES));
    }

    public void setSpecies(PetSpecies species) {
        entityData.set(SPECIES, species.ordinal());
    }

    public int petLevel() {
        return entityData.get(LEVEL);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2D, true) {
            @Override
            public boolean canUse() {
                return species() == PetSpecies.CRAB && super.canUse();
            }
        });
        goalSelector.addGoal(4, new TemptGoal(this, 1.1D, Ingredient.of(ModItems.PET_SNACK.get()), false));
        goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.4D, 8.0F, 2.5F, false));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.9D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        if (species() != PetSpecies.CRAB || target instanceof TamableAnimal pet && owner.is(pet.getOwner())) return false;
        return !(target instanceof Player victim) || !(owner instanceof Player attacker) || attacker.canHarmPlayer(victim);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SPECIES, 0);
        entityData.define(LEVEL, 1);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData group, @Nullable CompoundTag tag) {
        if (species() != PetSpecies.CRAB) setSpecies(PetSpecies.wildSnail(random));
        return super.finalizeSpawn(level, difficulty, reason, group, tag);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || tickCount % 40 != 0 || petLevel() < GIFT_LEVEL || !Profiles.server().is(Toggle.PETS)) return;
        if (!(getOwner() instanceof ServerPlayer owner) || owner.level() != level() || distanceToSqr(owner) > reach() * reach()) return;
        owner.addEffect(new MobEffectInstance(species().gift.get(), GIFT_TICKS, 0, true, false, true));
    }

    /** The gift reaches further as the pet grows. */
    private double reach() {
        return 8.0D + 2.0D * petLevel();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean snack = stack.is(ModItems.PET_SNACK.get());
        int xp = experienceOf(stack);
        if (!Profiles.of(level()).is(Toggle.PETS) || !(isTame() ? player.getUUID().equals(getOwnerUUID()) : snack)) return super.mobInteract(player, hand);
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (!isTame()) {
            spend(player, stack);
            tame(player);
            setPersistenceRequired();
            level().broadcastEntityEvent(this, (byte) 7);
        } else if (snack && getHealth() < getMaxHealth()) {
            spend(player, stack);
            heal(6.0F);
            playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.4F);
        } else if (xp > 0 && petLevel() < MAX_LEVEL) {
            spend(player, stack);
            gainExperience(xp);
            tell(player);
        } else if (player.isSecondaryUseActive()) {
            tell(player);
        } else {
            setOrderedToSit(!isOrderedToSit());
            getNavigation().stop();
        }
        return InteractionResult.CONSUME;
    }

    private static int experienceOf(ItemStack stack) {
        if (stack.is(ModItems.SMALL_PET_XP.get())) return 50;
        if (stack.is(ModItems.MEDIUM_PET_XP.get())) return 200;
        return stack.is(ModItems.BIG_PET_XP.get()) ? 800 : 0;
    }

    private static void spend(Player player, ItemStack stack) {
        if (!player.getAbilities().instabuild) stack.shrink(1);
    }

    private void tell(Player player) {
        player.displayClientMessage(petLevel() >= MAX_LEVEL ? Component.translatable("message.repalamod.pet.max", getDisplayName(), petLevel())
                : Component.translatable("message.repalamod.pet", getDisplayName(), petLevel(), experience, needed()), true);
    }

    /** Each level costs a little more than the one before. */
    private int needed() {
        return XP_PER_LEVEL * petLevel();
    }

    public void gainExperience(int amount) {
        experience += amount;
        int before = petLevel();
        while (petLevel() < MAX_LEVEL && experience >= needed()) {
            experience -= needed();
            entityData.set(LEVEL, petLevel() + 1);
        }
        if (petLevel() == before) return;
        grow();
        heal(getMaxHealth());
        playSound(SoundEvents.PLAYER_LEVELUP, 0.7F, 1.5F);
        if (level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.5D, getZ(), 12, 0.4D, 0.4D, 0.4D, 0.0D);
    }

    private void grow() {
        boolean crab = species() == PetSpecies.CRAB;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue((crab ? 14.0D : 10.0D) + 3.0D * (petLevel() - 1));
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(3.0D + 0.6D * (petLevel() - 1));
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean byPlayer) {
        super.dropCustomDeathLoot(source, looting, byPlayer);
        if (!isTame() && species().shell != null) spawnAtLocation(species().shell.get());
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.repalamod." + species().id());
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Species", species().id());
        tag.putInt("PetLevel", petLevel());
        tag.putInt("PetXp", experience);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (PetSpecies species : PetSpecies.values()) {
            if (species.id().equals(tag.getString("Species"))) setSpecies(species);
        }
        entityData.set(LEVEL, Math.max(1, Math.min(MAX_LEVEL, tag.getInt("PetLevel"))));
        experience = tag.getInt("PetXp");
        float health = getHealth();
        grow();
        setHealth(health);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.TURTLE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.TURTLE_DEATH;
    }
}
