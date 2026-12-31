package net.mew.repalamod.content.mount;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.mew.repalamod.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.Tags;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/** One of the three mounts: wild, it can be caught with a capture stone; called by its owner, it is ridden. */
public class MountEntity extends Animal implements PlayerRideableJumping {
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(MountEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<String> HORN = SynchedEntityData.defineId(MountEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> DIGGING = SynchedEntityData.defineId(MountEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> LEVEL = SynchedEntityData.defineId(MountEntity.class, EntityDataSerializers.INT);
    /** Upwards and downwards speed of the Ravirok, and what each tick adds to its flight. */
    private static final double CLIMB = 0.32D, DIVE = 0.4D;
    private static final float GLIDE = 0.026F;
    /** The keys of the player who rides, only known by the client. */
    public static BooleanSupplier climbs = () -> false, dives = () -> false;

    public final MountKind kind;
    private float jump;
    private boolean jumping;
    private int bite = -100;
    // digging
    private int dug;
    @Nullable
    private BlockPos digging;
    // steps of the rider
    @Nullable
    private Vec3 before;
    private double walked;

    public MountEntity(EntityType<? extends MountEntity> type, Level level, MountKind kind) {
        super(type, level);
        this.kind = kind;
        setMaxUpStep(1.0F);
        if (kind == MountKind.RAVIROK) moveControl = new FlyingMoveControl(this, 10, false);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder attributes(MountKind kind) {
        return createMobAttributes().add(Attributes.MAX_HEALTH, kind.wildHealth).add(Attributes.MOVEMENT_SPEED, kind == MountKind.TEDAROK ? 0.26D : 0.18D)
                .add(Attributes.FLYING_SPEED, 0.5D).add(Attributes.ATTACK_DAMAGE, 8.0D).add(Attributes.ATTACK_KNOCKBACK, 1.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, kind == MountKind.DANCAROK ? 0.8D : 0.2D);
    }

    /** On any solid ground under the sky, not only on grass: the Dancarok lives among stones. */
    public static boolean canSpawn(EntityType<MountEntity> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        BlockState ground = level.getBlockState(pos.below());
        return Profiles.server().is(Toggle.MOUNTS) && ground.isFaceSturdy(level, pos.below(), Direction.UP) && !ground.is(BlockTags.LEAVES) && !ground.is(BlockTags.LOGS) && level.getRawBrightness(pos, 0) > 8;
    }

    @Override
    protected void registerGoals() {
        // the constructor of the parent comes before the kind is known
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (level().isClientSide || isOwned()) return;
        if (kind != MountKind.TEDAROK) goalSelector.addGoal(0, new FloatGoal(this));
        if (kind == MountKind.DANCAROK) {
            goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.5D, true));
            targetSelector.addGoal(1, new HurtByTargetGoal(this));
        } else {
            goalSelector.addGoal(1, new PanicGoal(this, 1.5D));
        }
        goalSelector.addGoal(6, kind == MountKind.RAVIROK ? new WaterAvoidingRandomFlyingGoal(this, 1.0D) : new WaterAvoidingRandomStrollGoal(this, 1.0D));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        // same reason: the type is known, the kind is not
        if (!"ravirok".equals(EntityType.getKey(getType()).getPath())) return super.createNavigation(level);
        FlyingPathNavigation flight = new FlyingPathNavigation(this, level);
        flight.setCanOpenDoors(false);
        flight.setCanFloat(true);
        return flight;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(OWNER, Optional.empty());
        entityData.define(HORN, "");
        entityData.define(DIGGING, false);
        entityData.define(LEVEL, 0);
    }

    // --- Its owner ---------------------------------------------------------------------------------------------------

    public boolean isOwned() {
        return entityData.get(OWNER).isPresent();
    }

    public boolean isOwner(Entity entity) {
        return entityData.get(OWNER).filter(entity.getUUID()::equals).isPresent();
    }

    /** The metal of its horn, or nothing. */
    public String horn() {
        return entityData.get(HORN);
    }

    public boolean isDigging() {
        return entityData.get(DIGGING);
    }

    public int bite() {
        return bite;
    }

    void belongTo(ServerPlayer player, MountData data) {
        entityData.set(OWNER, Optional.of(player.getUUID()));
        goalSelector.removeAllGoals(goal -> !(goal instanceof LookAtPlayerGoal));
        update(data);
        setHealth(data.health);
    }

    /** After a level, a new name or another horn. */
    void update(MountData data) {
        entityData.set(LEVEL, data.level());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(data.maxHealth());
        setCustomName(data.name.isEmpty() ? null : Component.literal(data.name));
    }

    void wear(ItemStack horn) {
        entityData.set(HORN, horn.getItem() instanceof HornItem item ? item.metal : "");
    }

    /** Its owner keeps it: nothing of it is written with the world. */
    @Override
    public boolean shouldBeSaved() {
        return !isOwned() && super.shouldBeSaved();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isOwned() || isVehicle() || player.isSecondaryUseActive()) return super.mobInteract(player, hand);
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (!isOwner(player)) {
            player.displayClientMessage(Component.translatable("mount.repalamod.not_yours").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        player.setYRot(getYRot());
        player.setXRot(getXRot());
        player.startRiding(this);
        return InteractionResult.CONSUME;
    }

    /** With a capture stone: only once it is weak enough. */
    public InteractionResult capture(Player player, ItemStack stone) {
        if (isOwned() || !Profiles.of(level()).is(Toggle.MOUNTS)) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (getHealth() > getMaxHealth() * MountData.HEALED) {
            player.displayClientMessage(Component.translatable("mount.repalamod.too_strong", getDisplayName()).withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        ItemStack gem = ((MountGemItem) ModItems.MOUNT_GEMSTONE.get()).of(MountData.wild(kind));
        if (!player.getAbilities().instabuild) stone.shrink(1);
        if (!player.getInventory().add(gem)) player.drop(gem, false);
        level().playSound(null, blockPosition(), ModSounds.MOUNT_UNSUMMON.get(), getSoundSource(), 1.0F, 1.0F);
        Mounts.sparks(this);
        discard();
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() != null && isOwner(source.getEntity())) return false;
        if (isOwned() && (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.FALL))) return false;
        // the capture sword weakens, it never kills
        if (!isOwned() && source.getDirectEntity() instanceof Player hunter && hunter.getMainHandItem().is(ModItems.CAPTURE_SWORD.get())) amount = Math.min(amount, getHealth() - 1.0F);
        return amount > 0 && super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (isOwned() && !level().isClientSide) Mounts.killed(this);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        if (distance > 1.0F && kind != MountKind.RAVIROK) playSound((kind == MountKind.TEDAROK ? ModSounds.TEDAROK_WALK : ModSounds.DANCAROK_JUMP).get(), 0.4F, 1.0F);
        return false;
    }

    // --- Riding ------------------------------------------------------------------------------------------------------

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player && isOwner(player) ? player : super.getControllingPassenger();
    }

    @Override
    public boolean canSprint() {
        return true;
    }

    @Override
    public double getPassengersRidingOffset() {
        return switch (kind) {
            case RAVIROK -> 1.3D;
            case TEDAROK -> 1.5D;
            case DANCAROK -> 1.75D;
        };
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        setRot(player.getYRot(), player.getXRot() * 0.5F);
        yRotO = yBodyRot = yHeadRot = getYRot();
        setNoGravity(kind == MountKind.RAVIROK);
        if (!isControlledByLocalInstance() || kind == MountKind.RAVIROK || !onGround()) return;
        jumping = false;
        if (jump > 0) {
            Vec3 move = getDeltaMovement();
            double push = input.z > 0 ? 0.4D * jump : 0;
            setDeltaMovement(move.x - Mth.sin(getYRot() * Mth.DEG_TO_RAD) * push, kind.jump * jump, move.z + Mth.cos(getYRot() * Mth.DEG_TO_RAD) * push);
            jumping = true;
            hasImpulse = true;
            ForgeHooks.onLivingJump(this);
        }
        jump = 0;
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        float forward = player.zza;
        return new Vec3(player.xxa * 0.5F, 0, forward <= 0 ? forward * 0.25F : forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        boolean runs = player.isSprinting() && !(kind == MountKind.TEDAROK && onWater() && entityData.get(LEVEL) < MountKind.WATER_RUN_LEVEL);
        return runs ? kind.run : kind.walk;
    }

    private boolean onWater() {
        return level().getFluidState(BlockPos.containing(getX(), getY() - 0.1D, getZ())).is(FluidTags.WATER);
    }

    /** The Ravirok goes where its rider looks, up and down with the keys. It hardly walks. */
    @Override
    public void travel(Vec3 input) {
        if (kind != MountKind.RAVIROK || !(getControllingPassenger() instanceof Player)) {
            super.travel(input);
            return;
        }
        if (!isControlledByLocalInstance()) return;
        moveRelative(onGround() ? GLIDE * 0.3F : GLIDE, input);
        Vec3 move = getDeltaMovement();
        double lift = climbs.getAsBoolean() ? CLIMB : dives.getAsBoolean() ? -DIVE : 0;
        setDeltaMovement(move.x, move.y + (lift - move.y) * 0.4D, move.z);
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().multiply(0.91D, 1, 0.91D));
        calculateEntityAnimation(true);
    }

    @Override
    public boolean canStandOnFluid(FluidState fluid) {
        return kind == MountKind.TEDAROK && fluid.is(FluidTags.WATER);
    }

    @Override
    public void onPlayerJump(int power) {
        jump = power >= 90 ? 1.0F : 0.4F + 0.4F * Math.max(0, power) / 90.0F;
    }

    @Override
    public boolean canJump() {
        return kind != MountKind.RAVIROK && !jumping;
    }

    @Override
    public void handleStartJump(int power) {
        playSound((kind == MountKind.TEDAROK ? ModSounds.TEDAROK_WALK : ModSounds.DANCAROK_JUMP).get(), 0.4F, 1.0F);
    }

    @Override
    public void handleStopJump() {}

    @Override
    public void tick() {
        super.tick();
        if (kind == MountKind.TEDAROK && isInWater()) {
            if (CollisionContext.of(this).isAbove(LiquidBlock.STABLE_SHAPE, blockPosition(), true) && !level().getFluidState(blockPosition().above()).is(FluidTags.WATER)) setOnGround(true);
            else setDeltaMovement(getDeltaMovement().scale(0.5D).add(0, 0.05D, 0));
        }
        if (level().isClientSide) return;
        if (!isVehicle() && isOwned()) setNoGravity(false);
        if (kind == MountKind.RAVIROK && !onGround() && tickCount % 20 == 0) playSound(ModSounds.RAVIROK_FLAP.get(), 0.4F, 1.0F);
        if (!isOwned()) return;
        if (getControllingPassenger() instanceof ServerPlayer rider) {
            if (before != null) walked += Math.min(10, position().subtract(before).horizontalDistance());
            before = position();
            if (walked >= 4) {
                Mounts.tire(rider, (int) (walked / 4));
                walked %= 4;
            }
            if (isDigging()) dig(rider);
        } else {
            before = null;
            if (isDigging()) digs(false);
        }
    }

    // --- Digging -----------------------------------------------------------------------------------------------------

    void digs(boolean on) {
        entityData.set(DIGGING, on && kind == MountKind.DANCAROK);
        if (!on) crack(-1);
        dug = 0;
        digging = null;
    }

    private void crack(int stage) {
        if (digging != null) level().destroyBlockProgress(getId(), digging, stage);
    }

    /** The wall in front of it: as wide and as high as the horn allows, one higher or lower when the rider looks that way. */
    private List<BlockPos> wall(HornItem horn, float pitch) {
        Direction way = getDirection();
        AABB box = getBoundingBox();
        int size = horn.size, low = Mth.floor(box.minY + 0.01D) + (pitch < -30 ? 1 : pitch > 30 ? -1 : 0);
        boolean alongX = way.getAxis() == Direction.Axis.X;
        int side = Mth.floor(alongX ? getZ() : getX()) - (size - 1) / 2;
        double edge = alongX ? way.getStepX() > 0 ? box.maxX : box.minX : way.getStepZ() > 0 ? box.maxZ : box.minZ;
        int step = way.getStepX() + way.getStepZ(), first = step > 0 ? Mth.floor(edge - 0.01D) + 1 : Mth.floor(edge + 0.01D) - 1;
        List<BlockPos> wall = new ArrayList<>();
        // the second row is reached before the mount touches the first
        for (int row = 0; row < 2 && wall.isEmpty(); row++) {
            for (int up = 0; up < size; up++) {
                for (int across = 0; across < size; across++) {
                    int deep = first + row * step;
                    BlockPos pos = alongX ? new BlockPos(deep, low + up, side + across) : new BlockPos(side + across, low + up, deep);
                    if (breaks(horn, pos)) wall.add(pos);
                }
            }
        }
        return wall;
    }

    private static ItemStack tool(HornItem horn) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(RepalamodMod.id(horn.metal + "_pickaxe")));
    }

    private boolean breaks(HornItem horn, BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        if (state.isAir() || state.hasBlockEntity() || state.getDestroySpeed(level(), pos) < 0) return false;
        return state.is(BlockTags.MINEABLE_WITH_SHOVEL) || state.is(BlockTags.MINEABLE_WITH_PICKAXE) && tool(horn).isCorrectToolForDrops(state);
    }

    private int ticks(HornItem horn, BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        return Mth.ceil(state.getDestroySpeed(level(), pos) * 30 / horn.speed / (state.is(Tags.Blocks.OBSIDIAN) ? horn.obsidian : 1));
    }

    private void dig(ServerPlayer rider) {
        ItemStack stack = Mounts.horn(rider);
        if (!(stack.getItem() instanceof HornItem horn)) {
            Mounts.tell(rider, "no_horn", ChatFormatting.RED);
            digs(false);
            return;
        }
        List<BlockPos> wall = wall(horn, rider.getXRot());
        if (wall.isEmpty()) {
            crack(-1);
            dug = 0;
            digging = null;
            return;
        }
        // the hardest block decides for all
        BlockPos hardest = wall.get(0);
        for (BlockPos pos : wall) if (ticks(horn, pos) > ticks(horn, hardest)) hardest = pos;
        if (!hardest.equals(digging)) {
            crack(-1);
            digging = hardest;
        }
        int needed = Math.max(8, ticks(horn, hardest));
        crack(++dug * 10 / needed);
        if (dug < needed) return;
        crack(-1);
        dug = 0;
        digging = null;
        int broken = 0;
        ServerLevel level = rider.serverLevel();
        ItemStack tool = tool(horn);
        for (BlockPos pos : wall) {
            BlockState state = level.getBlockState(pos);
            int xp = Mounts.breaks(rider, pos);
            if (xp < 0) continue;
            Block.dropResources(state, level, pos, null, rider, tool);
            level.destroyBlock(pos, false, rider);
            if (xp > 0) state.getBlock().popExperience(level, pos, xp);
            broken++;
        }
        if (broken == 0) return;
        playSound(ModSounds.DANCAROK_DESTROY.get(), 0.6F, 1.0F);
        Mounts.wearHorn(rider, this);
        Mounts.tire(rider, 1 + broken / 5);
    }

    // --- The rest ----------------------------------------------------------------------------------------------------

    @Override
    public boolean doHurtTarget(Entity target) {
        level().broadcastEntityEvent(this, (byte) 4);
        return super.doHurtTarget(target);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == 4) bite = tickCount;
        else super.handleEntityEvent(event);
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
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setAge(0);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return switch (kind) {
            case RAVIROK -> ModSounds.RAVIROK_IDLE.get();
            case TEDAROK -> ModSounds.TEDAROK_IDLE.get();
            case DANCAROK -> ModSounds.DANCAROK_IDLE.get();
        };
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return kind == MountKind.RAVIROK ? SoundEvents.PARROT_HURT : SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return kind == MountKind.RAVIROK ? SoundEvents.PARROT_DEATH : SoundEvents.RAVAGER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (kind != MountKind.RAVIROK) playSound((kind == MountKind.TEDAROK ? ModSounds.TEDAROK_WALK : ModSounds.DANCAROK_WALK).get(), 0.15F, 1.0F);
    }

    @Override
    protected float getSoundVolume() {
        return 0.8F;
    }
}
