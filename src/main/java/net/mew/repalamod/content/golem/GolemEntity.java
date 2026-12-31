package net.mew.repalamod.content.golem;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModEffects;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Comparator;

/** The golem of Paladium: raised in a block with a stone, fed with metal, taught by its owner. */
public class GolemEntity extends AbstractGolem {
    private static final EntityDataAccessor<CompoundTag> SHEET = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Integer> WAKING = SynchedEntityData.defineId(GolemEntity.class, EntityDataSerializers.INT);
    /** Seconds before it can be used, seconds a fight lasts after the last blow, and ticks between two kibbles from the hand. */
    public static final int WAKING_TIME = 30, FIGHT = 300, MEAL = 9600;
    /** The game knows no more health than this: above it, each blow is made smaller instead. */
    private static final float GAME_HEALTH = 1024.0F;
    private static final int ALERT = 6000;

    private GolemSheet sheet = new GolemSheet();
    public final SimpleContainer storage = new SimpleContainer(16);
    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private int fighting, digesting, swing;
    private long alerted = -ALERT;

    public GolemEntity(EntityType<? extends GolemEntity> type, Level level) {
        super(type, level);
        setMaxUpStep(1.0F);
        setPersistenceRequired();
        bar.setVisible(false);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 200).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5D).add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new Fight());
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::hunts));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, WitherBoss.class, 10, true, false, this::hunts));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, GolemEntity.class, 10, true, false, this::hunts));
        targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, other -> isMad() && hunts(other)));
    }

    // --- What it is -------------------------------------------------------------------------------------------------

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SHEET, new CompoundTag());
        entityData.define(WAKING, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SHEET.equals(key) && level().isClientSide) sheet = GolemSheet.load(entityData.get(SHEET));
    }

    public GolemSheet sheet() {
        return sheet;
    }

    /** After each change of its sheet: its strength, its name, and what the players see. */
    public void changed() {
        if (level().isClientSide) return;
        float part = getHealth() / getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.min(GAME_HEALTH, sheet.health()));
        setHealth(isDeadOrDying() ? 0 : Math.max(0.5F, part * getMaxHealth()));
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(sheet.damage());
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(sheet.speed());
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(waking() > 0 ? 1 : 0.5D);
        setCustomName(sheet.name().isEmpty() ? null : Component.literal(sheet.name()));
        bar.setName(getDisplayName());
        entityData.set(SHEET, sheet.save());
    }

    /** Put in the world by its owner: half its health, and half a minute to find the rest. */
    void wake(GolemSheet sheet) {
        this.sheet = sheet;
        entityData.set(WAKING, WAKING_TIME);
        changed();
        setHealth(getMaxHealth() / 2);
    }

    public int waking() {
        return entityData.get(WAKING);
    }

    private boolean isMad() {
        return sheet.has(GolemSkill.MAD_GOLEM);
    }

    /** Its owner, and the operators in creative mode. */
    public boolean mayManage(Player player) {
        return sheet.isOwner(player) || player.isCreative() && player.hasPermissions(2);
    }

    /** What the game cannot count: its real health for one point of the game. */
    private float weight() {
        return Math.max(1.0F, sheet.health() / GAME_HEALTH);
    }

    public float life() {
        return getHealth() * weight();
    }

    // --- Life -------------------------------------------------------------------------------------------------------

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || waking() > 0 || sheet.broken() != null;
    }

    @Override
    public void aiStep() {
        if (swing > 0) swing--;
        super.aiStep();
        if (level().isClientSide) particles();
    }

    private void particles() {
        GolemItems.Cosmetic cosmetic = GolemItems.Cosmetic.of(sheet, GolemSheet.PARTICLES);
        if (cosmetic == null) return;
        double turn = tickCount / 10.0D;
        level().addParticle(cosmetic.look.equals("flame") ? ParticleTypes.FLAME : ParticleTypes.PORTAL, getX() + Math.cos(turn) * 1.3D, getY() + 2, getZ() + Math.sin(turn) * 1.3D, 0, 0, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive()) return;
        if (digesting > 0) digesting--;
        if (tickCount % 10 == 0 && waking() == 0 && sheet.broken() == null && sheet.has(GolemSkill.HOUSEWORK)) tidy(level);
        if (isMad() && horizontalCollision && getTarget() != null && tickCount % 10 == 0 && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) smash(level);
        if (tickCount % 20 != 0) return;
        if (fighting > 0) fighting--;
        if (waking() > 0) {
            if (fighting == 0) heal(sheet.health() / 2 / WAKING_TIME);
            entityData.set(WAKING, waking() - 1);
            if (waking() == 0) changed();
        } else if (fighting == 0 && sheet.broken() == null) {
            heal(1);
        }
        showBar(level);
    }

    /** Seen from thirty-two blocks. The golems of a farm, which do nothing but eat, keep theirs for the bad moments. */
    private void showBar(ServerLevel level) {
        bar.setProgress(getHealth() / getMaxHealth());
        bar.setVisible(!sheet.has(GolemSkill.DISCREET) && (!sheet.has(GolemSkill.PACIFICATION) || waking() > 0 || fighting > 0));
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(this) < 32 * 32) bar.addPlayer(player);
            else bar.removePlayer(player);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        bar.removeAllPlayers();
    }

    @Override
    public void heal(float amount) {
        super.heal(amount / weight());
    }

    /** What lies around it goes to its bags. */
    private void tidy(ServerLevel level) {
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(1, 0, 1), item -> item.isAlive() && !item.hasPickUpDelay())) {
            ItemStack left = storage.addItem(item.getItem());
            if (left.isEmpty()) item.discard();
            else item.setItem(left);
        }
    }

    /** Nothing holds a mad golem, not even the walls of a faction. */
    private void smash(ServerLevel level) {
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(getX() - 1.6D, getY() + 0.5D, getZ() - 1.6D), BlockPos.containing(getX() + 1.6D, getY() + 2.9D, getZ() + 1.6D))) {
            BlockState state = level.getBlockState(pos);
            float hardness = state.getDestroySpeed(level, pos);
            if (!state.isAir() && hardness >= 0 && hardness < 50 && state.getFluidState().isEmpty()) level.destroyBlock(pos, true, this);
        }
    }

    // --- Fights -----------------------------------------------------------------------------------------------------

    /** Whom it goes after by itself. */
    private boolean hunts(LivingEntity other) {
        if (other == this || sheet.has(GolemSkill.PACIFICATION) || !Profiles.server().is(Toggle.GOLEMS)) return false;
        if (other instanceof Player player) return !player.isCreative() && !player.isSpectator() && (isMad() || !sheet.knows(player));
        if (isMad()) return true;
        if (other instanceof WitherBoss) return sheet.chose(GolemChoice.WITHER, 1);
        return other instanceof GolemEntity golem && sheet.owner != null && !sheet.owner.equals(golem.sheet.owner);
    }

    /** It answers to anybody else who strikes it, never to its friends. */
    @Override
    public boolean canAttack(LivingEntity target) {
        if (sheet.has(GolemSkill.PACIFICATION) || target instanceof Player player && !isMad() && sheet.knows(player) || target instanceof WitherBoss && !isMad() && !sheet.chose(GolemChoice.WITHER, 1)) return false;
        return super.canAttack(target);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (target instanceof Enemy && sheet.chose(GolemChoice.WITHER, 1)) damage *= 1.3F;
        if (isMad()) damage *= 0.4F;
        LivingEntity second = target instanceof Player && sheet.has(GolemSkill.DESYNCHRONIZATION) ? level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(3), other -> other != target && hunts(other) && hasLineOfSight(other))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null) : null;
        if (second != null) {
            damage *= 0.6F;
            second.hurt(damageSources().mobAttack(this), damage);
        }
        level().broadcastEntityEvent(this, (byte) 4);
        playSound(SoundEvents.IRON_GOLEM_ATTACK, 1, 0.8F);
        return target.hurt(damageSources().mobAttack(this), damage);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isInvulnerableTo(source)) return false;
        boolean always = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (!always && source.is(DamageTypeTags.IS_EXPLOSION) && sheet.has(GolemSkill.SHIELD)) return false;
        float before = getHealth() / getMaxHealth();
        if (!super.hurt(source, always ? amount : amount * resistance(source) / weight())) return false;
        fighting = waking() > 0 ? 5 : FIGHT;
        if (!isAlive()) return true;
        float now = getHealth() / getMaxHealth();
        if (sheet.has(GolemSkill.DISMEMBERMENT) && (int) Math.ceil(now * 5) < (int) Math.ceil(before * 5)) quake();
        if (now <= 0.1F && before > 0.1F && sheet.has(GolemSkill.LAST_BREATH)) lastBreath(source.getEntity());
        alert(source);
        return true;
    }

    private float resistance(DamageSource source) {
        float part = waking() > 0 ? 0.8F : 1;
        boolean far = source.is(DamageTypeTags.IS_PROJECTILE);
        if (sheet.chose(GolemChoice.ADVANCED_RESISTANCE, 1)) part *= far ? 1.3F : 0.8F;
        if (sheet.chose(GolemChoice.ADVANCED_RESISTANCE, 3)) part *= far ? 0.7F : 1.2F;
        boolean magic = source.is(DamageTypeTags.WITCH_RESISTANT_TO) || source.is(net.minecraft.world.damagesource.DamageTypes.WITHER);
        if (sheet.chose(GolemChoice.SPECIALIZED_RESISTANCE, 1) && source.is(DamageTypeTags.IS_EXPLOSION)) part *= 0.3F;
        if (sheet.chose(GolemChoice.SPECIALIZED_RESISTANCE, 2) && source.is(DamageTypeTags.IS_FIRE)) part *= 0.3F;
        if (sheet.chose(GolemChoice.SPECIALIZED_RESISTANCE, 3) && magic) part *= 0.4F;
        if (sheet.chose(GolemChoice.SPECIALIZED_RESISTANCE, 4) && (source.is(net.minecraft.world.damagesource.DamageTypes.LAVA) || magic && !getFeetBlockState().getFluidState().isEmpty())) part *= 0.3F;
        return part;
    }

    /** Each fifth of its health lost stuns its enemies for five seconds, ten blocks around. */
    private void quake() {
        for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(10), other -> other != this && (hunts(other) || other instanceof Enemy))) {
            other.addEffect(new MobEffectInstance(ModEffects.PARALYSIS.get(), 100));
        }
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), getX(), getY() + 0.2D, getZ(), 200, 4, 0.1D, 4, 0.3D);
        playSound(SoundEvents.GENERIC_EXPLODE, 1, 0.6F);
    }

    private void lastBreath(@javax.annotation.Nullable Entity killer) {
        switch (sheet.choice(GolemChoice.LAST_BREATH)) {
            case 1 -> addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 2));
            case 2 -> addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
            case 3 -> {
                if (!(killer instanceof LivingEntity living)) return;
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
                living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200));
            }
            default -> {
                if (killer instanceof LivingEntity living) living.addEffect(new MobEffectInstance(MobEffects.WITHER, 200));
            }
        }
    }

    /** Paladium writes on Discord; here the owner is told in the game, wherever they are. */
    private void alert(DamageSource source) {
        if (!sheet.has(GolemSkill.ALERT) || sheet.owner == null || level().getGameTime() - alerted < ALERT) return;
        alerted = level().getGameTime();
        ServerPlayer owner = getServer().getPlayerList().getPlayer(sheet.owner);
        if (owner != null) owner.sendSystemMessage(Component.translatable("golem.repalamod.alert", getDisplayName(), source.getEntity() == null ? "?" : source.getEntity().getDisplayName(), getBlockX(), getBlockY(), getBlockZ()).withStyle(ChatFormatting.RED));
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 4) {
            swing = 10;
            playSound(SoundEvents.IRON_GOLEM_ATTACK, 1, 0.8F);
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** From 10 to 0 while its arms come down. */
    public int swing() {
        return swing;
    }

    private final class Fight extends MeleeAttackGoal {
        private int wait, magic;

        Fight() {
            super(GolemEntity.this, 1.0D, true);
        }

        @Override
        public void tick() {
            super.tick();
            wait = Math.max(0, wait - 1);
            magic = Math.max(0, magic - 1);
            LivingEntity target = getTarget();
            if (target == null || magic > 0 || !sheet.has(GolemSkill.MAGICIAN) || !hasLineOfSight(target)) return;
            magic = 600;
            switch (sheet.choice(GolemChoice.MAGICIAN)) {
                case 1 -> target.knockback(1, getX() - target.getX(), getZ() - target.getZ());
                case 2 -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), GolemEntity.this);
                case 3 -> target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60), GolemEntity.this);
                default -> target.setSecondsOnFire(5);
            }
            ((ServerLevel) level()).sendParticles(ParticleTypes.WITCH, target.getX(), target.getY(0.6D), target.getZ(), 25, 0.4D, 0.6D, 0.4D, 0.1D);
            playSound(SoundEvents.EVOKER_CAST_SPELL, 1, 0.8F);
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target, double distance) {
            if (wait > 0 || distance > getAttackReachSqr(target)) return;
            wait = sheet.has(GolemSkill.CARNAGE) ? 16 : 20;
            swing(InteractionHand.MAIN_HAND);
            doHurtTarget(target);
        }

        /** Three blocks beyond its body once a fighter has reached the last level. */
        @Override
        protected double getAttackReachSqr(LivingEntity target) {
            if (!sheet.has(GolemSkill.FIGHTER) || sheet.level < GolemSheet.MAX_LEVEL) return super.getAttackReachSqr(target);
            double reach = 3 + (getBbWidth() + target.getBbWidth()) / 2;
            return Math.max(reach * reach, super.getAttackReachSqr(target));
        }
    }

    // --- Death ------------------------------------------------------------------------------------------------------

    /** Its bags fall, and its soul goes to the keeper of its owner. A mad golem has none left. */
    @Override
    public void die(DamageSource source) {
        boolean first = !dead && !isRemoved();
        super.die(source);
        if (!first || !dead || !(level() instanceof ServerLevel level)) return;
        Containers.dropContents(level, blockPosition(), storage);
        storage.clearContent();
        if (isMad() || sheet.owner == null) return;
        ItemStack soul = GolemItems.soul(sheet, source.getEntity() == null ? Component.literal(source.getMsgId()) : source.getEntity().getDisplayName(), blockPosition());
        boolean kept = GolemKeeper.of(level.getServer()).keep(sheet.owner, soul);
        if (!kept) spawnAtLocation(soul);
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(sheet.owner);
        if (owner != null) owner.displayClientMessage((kept ? Component.translatable("golem.repalamod.kept") : Component.translatable("golem.repalamod.dropped", getBlockX(), getBlockY(), getBlockZ())).withStyle(ChatFormatting.GOLD), false);
    }

    // --- Hands ------------------------------------------------------------------------------------------------------

    private int food(ItemStack stack) {
        Item item = stack.getItem();
        int metal = item == ModItems.FINDIUM.get() ? 70 : item == net.mew.repalamod.registry.ModBlocks.FINDIUM_SET.block().get().asItem() ? 630 : 0;
        if (metal > 0) return sheet.has(GolemSkill.INNOVATIVE) ? metal : 0;
        if (item == GolemMetal.PALADIUM.block()) return 270;
        if (item == ModItems.PALADIUM_INGOT.get()) return 30;
        if (item == GolemMetal.TITANE.block()) return 18;
        if (item == ModItems.TITANE_INGOT.get()) return 2;
        if (item == GolemMetal.AMETHYST.block()) return 9;
        return item == ModItems.AMETHYST_INGOT.get() ? 1 : 0;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || isMad() || !isAlive()) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer user)) return InteractionResult.SUCCESS;
        if (!Profiles.server().is(Toggle.GOLEMS)) return Golems.say(user, "message.repalamod.disabled");
        ItemStack held = player.getItemInHand(hand);
        boolean mine = mayManage(player);
        if (sheet.broken() != null) {
            if (held.getItem() instanceof GolemItems.Wrench) GolemItems.Wrench.repair(user, this);
            else Golems.say(user, "golem.repalamod.broken");
            return InteractionResult.CONSUME;
        }
        if (mine && held.is(ModItems.GUARDIAN_HAMMER.get())) {
            held.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(hand));
            kill();
            return InteractionResult.CONSUME;
        }
        if (held.is(ModItems.GOLEM_FOOD.get()) && sheet.metal() != null) {
            if (digesting > 0) return Golems.say(user, "golem.repalamod.digesting");
            work(player, held);
            return InteractionResult.CONSUME;
        }
        int xp = food(held);
        if (xp > 0 && sheet.level < GolemSheet.MAX_LEVEL) {
            feed(player, held, xp);
            return InteractionResult.CONSUME;
        }
        if (mine) Golems.open(user, this, false);
        else if (sheet.knows(player) && sheet.has(GolemSkill.STORAGE)) Golems.open(user, this, true);
        else Golems.say(user, "golem.repalamod.not_yours");
        return InteractionResult.CONSUME;
    }

    /** One by one, or everything in the hand when sneaking. */
    private void feed(Player player, ItemStack held, int xp) {
        int count = player.isSecondaryUseActive() ? held.getCount() : 1, before = sheet.level;
        sheet.gain(xp * count);
        if (!player.getAbilities().instabuild) held.shrink(count);
        changed();
        playSound(sheet.level > before ? SoundEvents.PLAYER_LEVELUP : SoundEvents.IRON_GOLEM_REPAIR, 0.8F, 1.1F);
        ((ServerLevel) level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 2, getZ(), 14, 0.7D, 0.5D, 0.7D, 0);
    }

    /** A kibble from the hand becomes metal, and wears the golem out little by little. */
    private void work(Player player, ItemStack kibble) {
        GolemMetal metal = sheet.metal();
        spawnAtLocation(metal.made(), 1);
        sheet.wear[metal.ordinal()]++;
        digesting = MEAL;
        if (!player.getAbilities().instabuild) kibble.shrink(1);
        changed();
        playSound(SoundEvents.GENERIC_EAT, 1, 0.6F);
    }

    // --- Saving -----------------------------------------------------------------------------------------------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Golem", sheet.save());
        tag.put("Storage", storage.createTag());
        tag.putInt("Waking", waking());
        tag.putInt("Fighting", fighting);
        tag.putInt("Digesting", digesting);
        tag.putFloat("Part", getHealth() / getMaxHealth());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        sheet = GolemSheet.load(tag.getCompound("Golem"));
        storage.fromTag(tag.getList("Storage", Tag.TAG_COMPOUND));
        entityData.set(WAKING, tag.getInt("Waking"));
        fighting = tag.getInt("Fighting");
        digesting = tag.getInt("Digesting");
        changed();
        if (tag.contains("Part") && tag.getFloat("Part") > 0) setHealth(getMaxHealth() * tag.getFloat("Part"));
    }

    // --- Sounds and others ------------------------------------------------------------------------------------------

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 0.7F, 0.8F);
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ModItems.GUARDIAN_STONE.get());
    }
}
