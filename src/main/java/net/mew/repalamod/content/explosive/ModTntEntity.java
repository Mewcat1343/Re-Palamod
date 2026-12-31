package net.mew.repalamod.content.explosive;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

public class ModTntEntity extends PrimedTnt {
    private static final EntityDataAccessor<BlockState> BLOCK = SynchedEntityData.defineId(ModTntEntity.class, EntityDataSerializers.BLOCK_STATE);
    private static final int SPONGE_RADIUS = 6;
    private static final double WITHER_RADIUS = 8.0D;

    @Nullable
    private LivingEntity igniter;

    public ModTntEntity(EntityType<? extends ModTntEntity> type, Level level) {
        super(type, level);
    }

    ModTntEntity(Level level, BlockPos pos, BlockState block, @Nullable LivingEntity igniter, int fuse) {
        this(ModEntities.TNT.get(), level);
        setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        xo = getX();
        yo = getY();
        zo = getZ();
        setDeltaMovement(0.0D, 0.2D, 0.0D);
        setFuse(fuse);
        entityData.set(BLOCK, block);
        this.igniter = igniter;
    }

    public BlockState block() {
        return entityData.get(BLOCK);
    }

    /** Whoever lit it, so that claim mods and death messages know. */
    @Nullable
    @Override
    public LivingEntity getOwner() {
        return igniter;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(BLOCK, Blocks.TNT.defaultBlockState());
    }

    @Override
    protected void explode() {
        if (!(level() instanceof ServerLevel level)) return;
        ModTntBlock.Kind kind = block().getBlock() instanceof ModTntBlock tnt ? tnt.kind() : ModTntBlock.Kind.LESS_KAWAII;
        if (kind == ModTntBlock.Kind.SPONGE) {
            soak(level);
            return;
        }
        float power = kind.power * (float) Profiles.server().get(Rate.EXPLOSION_POWER);
        boolean kawaii = kind == ModTntBlock.Kind.KAWAII;
        level.explode(this, getX(), getY(0.0625D), getZ(), power, kawaii ? Level.ExplosionInteraction.NONE : Level.ExplosionInteraction.TNT);
        if (kawaii) level.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.0D, getZ(), 30, 2.0D, 1.0D, 2.0D, 0.1D);
        if (kind == ModTntBlock.Kind.WITHER) {
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(WITHER_RADIUS))) {
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1), this);
            }
        }
    }

    private void soak(ServerLevel level) {
        BlockPos center = blockPosition();
        for (BlockPos pos : BlockPos.withinManhattan(center, SPONGE_RADIUS, SPONGE_RADIUS, SPONGE_RADIUS)) {
            if (pos.distSqr(center) > SPONGE_RADIUS * SPONGE_RADIUS) continue;
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof LiquidBlock && state.getFluidState().is(FluidTags.WATER)) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }
        level.playSound(null, center, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 2.0F, 0.8F);
        level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.5D, getZ(), 80, 2.0D, 1.0D, 2.0D, 0.1D);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Block", NbtUtils.writeBlockState(block()));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        BlockState saved = NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), tag.getCompound("Block"));
        entityData.set(BLOCK, saved.isAir() ? ModBlocks.LESS_KAWAII_TNT.get().defaultBlockState() : saved);
    }
}
