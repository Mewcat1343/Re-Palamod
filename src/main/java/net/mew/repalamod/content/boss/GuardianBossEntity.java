package net.mew.repalamod.content.boss;

import net.mew.repalamod.content.corruption.CorruptedMonster;
import net.mew.repalamod.content.corruption.Corruption;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** A guardian: it rises for three seconds, then hits hard and casts one of its two powers after a visible pause. */
public class GuardianBossEntity extends Monster {
    public static final int RISING_TICKS = 60;
    /** What the client hears of its gestures. The four arrows of the hunter follow {@link #SECOND_POWER}. */
    private static final byte PUNCH = 100, FIRST_POWER = 101, SECOND_POWER = 102;
    private static final int DEATH_TICKS = 34, ARROWS = 4;
    private static final int CAST_TICKS = 25, REST_TICKS = 110, ANGRY_REST_TICKS = 65, MAX_HELPERS = 4;
    /** One blow never takes more: explosives and enchanted blades do not end the fight at once. */
    private static final float MAX_BLOW = 40.0F;
    private static final String HELPER = "repalamod_guardian_helper";
    private static final EntityDataAccessor<Integer> RISING = SynchedEntityData.defineId(GuardianBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CASTING = SynchedEntityData.defineId(GuardianBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DARK = SynchedEntityData.defineId(GuardianBossEntity.class, EntityDataSerializers.BOOLEAN);

    private final BossKind kind;
    private final ServerBossEvent bar;
    private int rest = REST_TICKS, cast;
    private boolean secondPower;
    private Vec3 aim = Vec3.ZERO;
    private int arrows;
    /** On the client: the gesture under way, 0 for none, and the tick when it began. */
    private int gesture, gestureStart;

    public GuardianBossEntity(EntityType<? extends GuardianBossEntity> type, Level level, BossKind kind) {
        super(type, level);
        this.kind = kind;
        this.bar = new ServerBossEvent(getDisplayName(), kind.bar, BossEvent.BossBarOverlay.NOTCHED_10);
        this.xpReward = 400;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes(BossKind kind) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, kind.health).add(Attributes.ATTACK_DAMAGE, kind.damage)
                .add(Attributes.MOVEMENT_SPEED, 0.27D).add(Attributes.FOLLOW_RANGE, 40.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.9D)
                .add(Attributes.ARMOR, 8.0D).add(Attributes.ATTACK_KNOCKBACK, 0.8D);
    }

    public BossKind kind() {
        return kind;
    }

    /** Called once, by the key: the profile of the world decides how long the fight lasts. */
    public void rise() {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.max(20.0D, kind.health * Profiles.server().get(Rate.BOSS_HEALTH)));
        setHealth(getMaxHealth());
        entityData.set(RISING, RISING_TICKS);
        playSound(SoundEvents.WITHER_SPAWN, 1.5F, 1.3F);
    }

    /** From 1 when the guardian leaves the ground to 0 when it stands. */
    public float rising(float partialTick) {
        return Math.max(0.0F, entityData.get(RISING) - partialTick) / RISING_TICKS;
    }

    public boolean isCasting() {
        return entityData.get(CASTING);
    }

    /** The dark guardians of the largest dungeons. */
    public boolean isDark() {
        return entityData.get(DARK);
    }

    public void darken() {
        entityData.set(DARK, true);
        setCustomName(Component.translatable("entity.repalamod.dark_guardian", getType().getDescription()));
    }

    public boolean isPunching() {
        return gesture == PUNCH;
    }

    /** -1 when no power is shown, 0 for the first one, then the second and its colours. */
    public int power() {
        return gesture < FIRST_POWER ? -1 : gesture - FIRST_POWER;
    }

    public int gestureStart() {
        return gestureStart;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id >= PUNCH && id < SECOND_POWER + ARROWS) {
            gesture = id;
            gestureStart = tickCount;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        level().broadcastEntityEvent(this, PUNCH);
        return super.doHurtTarget(target);
    }

    /** Longer than for the others: the body has to fall. */
    @Override
    protected void tickDeath() {
        if (++deathTime < DEATH_TICKS || level().isClientSide || isRemoved()) return;
        level().broadcastEntityEvent(this, (byte) 60);
        remove(RemovalReason.KILLED);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(RISING, 0);
        entityData.define(CASTING, false);
        entityData.define(DARK, false);
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || entityData.get(RISING) > 0;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide && random.nextInt(isCasting() ? 1 : 4) == 0) {
            level().addParticle(particle(), getRandomX(0.8D), getRandomY(), getRandomZ(0.8D), 0.0D, 0.04D, 0.0D);
        }
    }

    private ParticleOptions particle() {
        return switch (kind) {
            case MANELIOS -> ParticleTypes.SPLASH;
            case NIMBRIA -> ParticleTypes.ELECTRIC_SPARK;
            case TALIKUS -> ParticleTypes.SPORE_BLOSSOM_AIR;
            case VITALYS -> ParticleTypes.CRIT;
            case VORAGOS -> ParticleTypes.WITCH;
        };
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        bar.setProgress(getHealth() / getMaxHealth());
        int rising = entityData.get(RISING);
        if (rising <= 0) return;
        entityData.set(RISING, rising - 1);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn().isAir() ? Blocks.STONE.defaultBlockState() : getBlockStateOn()),
                getX(), getY() + 0.1D, getZ(), 8, 0.8D, 0.1D, 0.8D, 0.1D);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (cast > 0) {
            getNavigation().stop();
            warn();
            if (--cast == 0) {
                entityData.set(CASTING, false);
                unleash((ServerLevel) level());
                secondPower = !secondPower;
                rest = getHealth() < getMaxHealth() / 2 ? ANGRY_REST_TICKS : REST_TICKS;
            }
            return;
        }
        if (target == null || !target.isAlive() || --rest > 0 || distanceToSqr(target) > 24 * 24 || !hasLineOfSight(target)) return;
        cast = CAST_TICKS;
        aim = target.position();
        entityData.set(CASTING, true);
        level().broadcastEntityEvent(this, secondPower ? (byte) (SECOND_POWER + (kind == BossKind.VITALYS ? arrows : 0)) : FIRST_POWER);
        playSound(castSound(), 1.5F, 0.8F);
    }

    /** Shows where the blow will land, long enough to step aside. */
    private void warn() {
        boolean around = kind == BossKind.VITALYS || kind == BossKind.MANELIOS || kind == BossKind.VORAGOS;
        Vec3 place = around && !secondPower ? position() : aim;
        double radius = radius();
        for (int i = 0; i < 12; i++) {
            double angle = Math.PI * 2 * (i + (cast % 4) / 4.0D) / 12;
            ((ServerLevel) level()).sendParticles(particle(), place.x + Math.cos(angle) * radius, place.y + 0.2D, place.z + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
        }
    }

    private double radius() {
        return switch (kind) {
            case MANELIOS -> secondPower ? 2.5D : 7.0D;
            case NIMBRIA -> secondPower ? 1.0D : 3.0D;
            case TALIKUS -> secondPower ? 1.0D : 3.0D;
            case VITALYS -> secondPower ? 1.0D : 3.0D;
            case VORAGOS -> secondPower ? 1.0D : 8.0D;
        };
    }

    private void unleash(ServerLevel level) {
        switch (kind) {
            case MANELIOS -> {
                if (secondPower) geyser(level);
                else wave(level);
            }
            case NIMBRIA -> {
                if (secondPower) shoot(level);
                else drill(level);
            }
            case TALIKUS -> {
                if (secondPower) callHelpers(level);
                else plant(level);
            }
            case VITALYS -> {
                if (secondPower) arrows(level);
                else callHelpers(level);
            }
            case VORAGOS -> {
                if (secondPower) callCorrupted(level);
                else devour(level);
            }
        }
    }

    private List<LivingEntity> victims(Vec3 center, double radius) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(32.0D), target -> target != this && !target.getPersistentData().getBoolean(HELPER)
                && target.position().distanceToSqr(center) <= radius * radius && !(target instanceof Player player && (player.isCreative() || player.isSpectator())));
    }

    private void wave(ServerLevel level) {
        for (LivingEntity target : victims(position(), radius())) {
            if (!target.hurt(damageSources().indirectMagic(this, this), 6.0F)) continue;
            target.knockback(1.6D, getX() - target.getX(), getZ() - target.getZ());
            target.hurtMarked = true;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
        }
        level.sendParticles(ParticleTypes.FALLING_WATER, getX(), getY() + 1.0D, getZ(), 300, 4.0D, 0.6D, 4.0D, 0.0D);
        playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.0F, 0.6F);
    }

    private void geyser(ServerLevel level) {
        for (LivingEntity target : victims(aim, radius())) {
            if (!target.hurt(damageSources().indirectMagic(this, this), 5.0F)) continue;
            target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 1.1D, 0.0D));
            target.hurtMarked = true;
        }
        level.sendParticles(ParticleTypes.CLOUD, aim.x, aim.y + 1.5D, aim.z, 80, 0.5D, 1.5D, 0.5D, 0.05D);
        playSound(SoundEvents.GENERIC_SPLASH, 2.0F, 0.8F);
    }

    /** The drill comes out of the ground where the target stood. */
    private void drill(ServerLevel level) {
        BossPropEntity.show(level, BossPropEntity.Kind.DRILL, aim, getYRot());
        BlockPos below = BlockPos.containing(aim).below();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(below).isAir() ? Blocks.STONE.defaultBlockState() : level.getBlockState(below)), aim.x, aim.y + 0.4D, aim.z, 120, 1.2D, 0.6D, 1.2D, 0.2D);
        for (LivingEntity target : victims(aim, radius())) {
            if (!target.hurt(damageSources().indirectMagic(this, this), 9.0F)) continue;
            target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 0.6D, 0.0D));
            target.hurtMarked = true;
        }
        playSound(SoundEvents.GRINDSTONE_USE, 2.0F, 0.5F);
    }

    /** A straight line that goes through everybody. */
    private void shoot(ServerLevel level) {
        Vec3 from = getEyePosition(), way = aim.add(0.0D, 1.0D, 0.0D).subtract(from).normalize();
        for (double far = 1.0D; far < 24.0D; far += 0.5D) {
            Vec3 at = from.add(way.scale(far));
            if (level.getBlockState(BlockPos.containing(at)).isSolidRender(level, BlockPos.containing(at))) break;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 3, 0.1D, 0.1D, 0.1D, 0.02D);
            for (LivingEntity target : victims(at.subtract(0.0D, 1.0D, 0.0D), 1.6D)) if (target.hurt(damageSources().indirectMagic(this, this), 7.0F)) target.knockback(1.2D, -way.x, -way.z);
        }
        playSound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 2.0F, 0.6F);
    }

    private void plant(ServerLevel level) {
        BossPropEntity.show(level, BossPropEntity.Kind.PLANT, aim, getYRot());
        for (LivingEntity target : victims(aim, 2.0D)) target.hurt(damageSources().indirectMagic(this, this), 5.0F);
        spores(level);
    }

    private void spores(ServerLevel level) {
        AreaEffectCloud cloud = new AreaEffectCloud(level, aim.x, aim.y, aim.z);
        cloud.setOwner(this);
        cloud.setRadius(3.5F);
        cloud.setDuration(140);
        cloud.setWaitTime(5);
        cloud.setFixedColor(0x7FB238);
        cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
        level.addFreshEntity(cloud);
        playSound(SoundEvents.FUNGUS_BREAK, 2.0F, 0.6F);
    }

    /** Two mossy walkers, or two archers of the hunter, as long as the last ones are not in the way. */
    private void callHelpers(ServerLevel level) {
        long present = level.getEntitiesOfClass(Monster.class, getBoundingBox().inflate(32.0D), GuardianBossEntity::isHelper).size();
        for (int i = 0; i < 2 && present + i < MAX_HELPERS; i++) {
            Monster helper = kind == BossKind.VITALYS ? EntityType.SKELETON.create(level) : EntityType.ZOMBIE.create(level);
            if (helper == null) return;
            BlockPos place = blockPosition().offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
            helper.moveTo(place, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(helper)) helper.moveTo(position());
            helper.finalizeSpawn(level, level.getCurrentDifficultyAt(place), MobSpawnType.MOB_SUMMONED, null, null);
            helper.setItemSlot(EquipmentSlot.HEAD, new ItemStack(kind == BossKind.VITALYS ? Items.CARVED_PUMPKIN : Items.MOSS_BLOCK));
            helper.setDropChance(EquipmentSlot.HEAD, 0.0F);
            helper.getPersistentData().putBoolean(HELPER, true);
            helper.setTarget(getTarget());
            level.addFreshEntityWithPassengers(helper);
        }
    }

    /** Red burns, orange hits harder, green poisons and black blinds. */
    private void arrows(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null) return;
        Vec3 from = getEyePosition(), line = target.getEyePosition().subtract(from);
        for (int i = -2; i <= 2; i++) {
            Vec3 way = line.yRot(i * 0.13F);
            Arrow arrow = new Arrow(level, this);
            arrow.setPos(from.add(way.normalize().scale(1.4D)));
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            arrow.setBaseDamage(arrows == 1 ? 4.0D : 2.5D);
            switch (arrows) {
                case 0 -> arrow.setSecondsOnFire(10);
                case 2 -> arrow.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
                case 3 -> arrow.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60));
                default -> {}
            }
            arrow.shoot(way.x, way.y + way.horizontalDistance() * 0.08D, way.z, 1.9F, 1.0F);
            level.addFreshEntity(arrow);
        }
        arrows = (arrows + 1) % ARROWS;
        playSound(SoundEvents.CROSSBOW_SHOOT, 2.0F, 0.7F);
    }

    /** Called by a guardian: such a creature comes back as long as its master lives. */
    public static boolean isHelper(Entity entity) {
        return entity.getPersistentData().getBoolean(HELPER);
    }

    /** Fills whoever stands near with corruption, and feeds on it. */
    private void devour(ServerLevel level) {
        for (LivingEntity target : victims(position(), radius())) {
            if (target instanceof CorruptedMonster || !target.hurt(damageSources().indirectMagic(this, this), 7.0F)) continue;
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80), this);
            if (target instanceof Player player && !Corruption.immune(player)) Corruption.add(player, 20);
            heal(4.0F);
        }
        level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.0D, getZ(), 300, 4.0D, 0.8D, 4.0D, 0.2D);
        playSound(SoundEvents.WITHER_SHOOT, 2.0F, 0.5F);
    }

    /** Three of its creatures, as long as the last ones are not in the way. */
    private void callCorrupted(ServerLevel level) {
        long present = level.getEntitiesOfClass(Monster.class, getBoundingBox().inflate(32.0D), monster -> monster.getPersistentData().getBoolean(HELPER)).size();
        for (int i = 0; i < 3 && present + i < MAX_HELPERS; i++) {
            Monster helper = i == 2 ? ModEntities.CORRUPTED_SKELETON.get().create(level) : ModEntities.CORRUPTED_ZOMBIE.get().create(level);
            if (helper == null) return;
            BlockPos place = blockPosition().offset(random.nextInt(7) - 3, 0, random.nextInt(7) - 3);
            helper.moveTo(place, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(helper)) helper.moveTo(position());
            helper.finalizeSpawn(level, level.getCurrentDifficultyAt(place), MobSpawnType.MOB_SUMMONED, null, null);
            helper.getPersistentData().putBoolean(HELPER, true);
            helper.setTarget(getTarget());
            level.addFreshEntityWithPassengers(helper);
        }
        playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 2.0F, 0.6F);
    }

    private SoundEvent castSound() {
        return switch (kind) {
            case MANELIOS -> SoundEvents.ELDER_GUARDIAN_AMBIENT;
            case NIMBRIA -> SoundEvents.PISTON_EXTEND;
            case TALIKUS -> SoundEvents.RAVAGER_ROAR;
            case VITALYS -> SoundEvents.CROSSBOW_LOADING_START;
            case VORAGOS -> SoundEvents.WARDEN_ROAR;
        };
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (entityData.get(RISING) > 0 && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        if (source.getEntity() != null && source.getEntity().getPersistentData().getBoolean(HELPER)) return false;
        return super.hurt(source, source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) ? amount : Math.min(amount, MAX_BLOW));
    }

    /** Neither its own spores nor the paralysing radios. */
    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect().isBeneficial() && super.canBeAffected(effect);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return true;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        bar.setName(getDisplayName());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Rising", entityData.get(RISING));
        tag.putBoolean("Dark", isDark());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(RISING, tag.getInt("Rising"));
        entityData.set(DARK, tag.getBoolean("Dark"));
        if (hasCustomName()) bar.setName(getDisplayName());
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_DEATH;
    }

    @Override
    protected float getStandingEyeHeight(net.minecraft.world.entity.Pose pose, net.minecraft.world.entity.EntityDimensions size) {
        return size.height * 0.85F;
    }
}
