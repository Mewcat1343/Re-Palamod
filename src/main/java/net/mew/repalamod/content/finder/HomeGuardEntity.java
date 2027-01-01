package net.mew.repalamod.content.finder;

import net.mew.repalamod.content.travel.Homes;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

/** The ghost of a player, where they have a home. Nothing touches it until a housing stone wakes it; then it fights for the home. */
public class HomeGuardEntity extends Monster {
    /** Ticks it can be seen for. */
    static final int LIFE = 2_400;
    /** What waking it costs a tool of endium. */
    private static final int WEAR = 100;
    private static final EntityDataAccessor<String> PLAYER = SynchedEntityData.defineId(HomeGuardEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> AWAKE = SynchedEntityData.defineId(HomeGuardEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private Homes.Found found;
    private int left = LIFE;

    public HomeGuardEntity(EntityType<? extends HomeGuardEntity> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.MOVEMENT_SPEED, 0.33);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PLAYER, "");
        entityData.define(AWAKE, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, true));
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 16));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    void stand(Homes.Found found) {
        this.found = found;
        entityData.set(PLAYER, found.name());
        moveTo(found.pos().getX() + 0.5, found.pos().getY(), found.pos().getZ() + 0.5, random.nextFloat() * 360, 0);
        setYHeadRot(getYRot());
        setYBodyRot(getYRot());
        setNoGravity(true);
        setCustomNameVisible(true);
        showName();
    }

    /** For the pictures. */
    public static void show(ServerLevel level, net.minecraft.core.BlockPos pos, String player) {
        HomeGuardEntity guard = net.mew.repalamod.registry.ModEntities.HOME_GUARD.get().create(level);
        if (guard == null) return;
        guard.stand(new Homes.Found(java.util.UUID.randomUUID(), player, "base", pos));
        guard.setYRot(180);
        guard.setYHeadRot(180);
        guard.setYBodyRot(180);
        level.addFreshEntity(guard);
    }

    public String player() {
        return entityData.get(PLAYER);
    }

    public boolean isAwake() {
        return entityData.get(AWAKE);
    }

    private void showName() {
        if (found == null) return;
        Component time = Component.literal(String.format(" (%d:%02d)", left / 1200, left / 20 % 60)).withStyle(ChatFormatting.GRAY);
        Component name = Component.literal(found.name()).withStyle(ChatFormatting.RED);
        setCustomName((found.home() == null ? Component.translatable("entity.repalamod.home_guard.rest", name) : Component.translatable("entity.repalamod.home_guard.home", name)).withStyle(ChatFormatting.YELLOW).append(time));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (--left <= 0 || found == null) discard();
        else if (left % 20 == 0) showName();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean tool = held.is(ModItems.ENDIUM_PICKAXE.get()) || held.is(ModItems.ENDIUM_AXE.get()) || held.is(ModItems.ENDIUM_SHOVEL.get());
        if (isAwake() || !tool && !held.is(ModItems.HOUSING_STONE.get())) return InteractionResult.PASS;
        if (!(level() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        if (tool) held.hurtAndBreak(WEAR, player, each -> each.broadcastBreakEvent(hand));
        entityData.set(AWAKE, true);
        setNoGravity(false);
        if (!player.isCreative()) setTarget(player);
        playSound(SoundEvents.ENDERMAN_SCREAM, 1, 0.7F);
        level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1, getZ(), 30, 0.4, 0.8, 0.4, 0.05);
        player.sendSystemMessage(Component.translatable("message.repalamod.home_finder.fight", player()).withStyle(ChatFormatting.GOLD));
        return InteractionResult.CONSUME;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (found == null || !(level() instanceof ServerLevel level) || !(source.getEntity() instanceof ServerPlayer winner)) return;
        Homes.of(level.getServer()).erase(found);
        winner.sendSystemMessage(Component.translatable(found.home() == null ? "message.repalamod.home_finder.beaten_rest" : "message.repalamod.home_finder.beaten", player()).withStyle(ChatFormatting.GREEN));
    }

    // --- A ghost -------------------------------------------------------------------------------------------------------

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return !isAwake() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(source);
    }

    @Override
    protected boolean isImmobile() {
        return !isAwake() || super.isImmobile();
    }

    @Override
    public boolean isPushable() {
        return isAwake() && super.isPushable();
    }

    @Override
    protected void doPush(Entity other) {
        if (isAwake()) super.doPush(other);
    }

    @Override
    public boolean isAttackable() {
        return isAwake();
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return isAwake() && super.canBeSeenAsEnemy();
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return isAwake() && super.canAttack(target);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }
}
