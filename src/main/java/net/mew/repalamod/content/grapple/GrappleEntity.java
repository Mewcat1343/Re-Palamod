package net.mew.repalamod.content.grapple;

import net.mew.repalamod.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The end of a rope. A hook pulls its owner to it; a web holds them like a pendulum, for a short time. The client moves
 * its own player: the server only decides when the rope lets go, and forgets the fall meanwhile.
 */
public class GrappleEntity extends Projectile {
    public static final double RANGE = 40.0D;
    private static final double SPEED = 2.6D, PULL = 0.28D, MAX_PULL = 1.25D, ARRIVED = 2.2D, SHORTENING = 0.985D;
    /** Shorter than the time after which the server takes a hanging player for a cheater. */
    private static final int WEB_LIFE = 75, HOOK_LIFE = 100;
    private static final EntityDataAccessor<Boolean> HOOKED = SynchedEntityData.defineId(GrappleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> WEB = SynchedEntityData.defineId(GrappleEntity.class, EntityDataSerializers.BOOLEAN);
    /** One map for each side: in single player both live in the same game. */
    private static final Map<UUID, GrappleEntity> SERVER = new HashMap<>(), CLIENT = new HashMap<>();

    private int hookedTicks;
    private double length;

    public GrappleEntity(EntityType<? extends GrappleEntity> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    GrappleEntity(Level level, Player owner, boolean web) {
        this(ModEntities.GRAPPLE.get(), level);
        setOwner(owner);
        entityData.set(WEB, web);
        setPos(owner.getX(), owner.getEyeY() - 0.2D, owner.getZ());
        setDeltaMovement(owner.getLookAngle().scale(SPEED));
    }

    @Nullable
    public static GrappleEntity of(Player player) {
        GrappleEntity rope = (player.level().isClientSide ? CLIENT : SERVER).get(player.getUUID());
        return rope == null || rope.isRemoved() || rope.level() != player.level() ? null : rope;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(HOOKED, false);
        entityData.define(WEB, false);
    }

    public boolean isWeb() {
        return entityData.get(WEB);
    }

    public boolean isHooked() {
        return entityData.get(HOOKED);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(getOwner() instanceof Player player) || !player.isAlive() || player.level() != level() || distanceToSqr(player) > RANGE * RANGE * 1.5D) {
            if (!level().isClientSide) discard();
            return;
        }
        (level().isClientSide ? CLIENT : SERVER).put(player.getUUID(), this);
        if (!level().isClientSide && !holds(player)) {
            discard();
        } else if (!isHooked()) {
            fly(player);
        } else {
            hold(player);
        }
    }

    private boolean holds(Player player) {
        return player.getMainHandItem().getItem() instanceof GrappleItem item && item.web == isWeb() || player.getOffhandItem().getItem() instanceof GrappleItem other && other.web == isWeb();
    }

    private void fly(Player player) {
        Vec3 from = position(), to = from.add(getDeltaMovement());
        BlockHitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() == HitResult.Type.MISS) {
            setPos(to.x, to.y, to.z);
            if (!level().isClientSide && distanceToSqr(player) > RANGE * RANGE) discard();
            return;
        }
        setPos(hit.getLocation().x, hit.getLocation().y, hit.getLocation().z);
        setDeltaMovement(Vec3.ZERO);
        if (level().isClientSide) return;
        entityData.set(HOOKED, true);
        playSound(isWeb() ? SoundEvents.SLIME_BLOCK_PLACE : SoundEvents.CHAIN_PLACE, 1.0F, 1.2F);
    }

    private void hold(Player player) {
        setDeltaMovement(Vec3.ZERO);
        Vec3 rope = position().subtract(player.position().add(0.0D, player.getBbHeight() * 0.7D, 0.0D));
        double distance = rope.length();
        if (hookedTicks++ == 0) length = distance;
        player.resetFallDistance();
        if (!level().isClientSide) {
            boolean arrived = !isWeb() && distance < ARRIVED;
            boolean gone = level().getBlockState(blockPosition()).isAir() && level().noCollision(this, getBoundingBox().inflate(0.1D));
            if (arrived || gone || player.isPassenger() || hookedTicks > (isWeb() ? WEB_LIFE : HOOK_LIFE)) discard();
            return;
        }
        if (!player.isLocalPlayer() || distance < 0.01D) return;
        Vec3 way = rope.scale(1.0D / distance), motion = player.getDeltaMovement();
        if (isWeb()) {
            length = Math.max(2.0D, length * SHORTENING);
            double away = motion.dot(way);
            if (distance > length) {
                if (away < 0.0D) motion = motion.subtract(way.scale(away));
                motion = motion.add(way.scale(Math.min(0.35D, (distance - length) * 0.25D)));
            }
            Vec3 look = player.getLookAngle();
            motion = motion.add(look.x * 0.03D, 0.0D, look.z * 0.03D);
        } else if (distance < ARRIVED) {
            // a last push, to climb on the edge
            motion = new Vec3(motion.x * 0.5D, 0.42D, motion.z * 0.5D);
        } else {
            motion = motion.scale(0.85D).add(way.scale(PULL));
        }
        double speed = motion.length();
        player.setDeltaMovement(speed > MAX_PULL ? motion.scale(MAX_PULL / speed) : motion);
    }

    @Override
    public void onClientRemoval() {
        forget();
        super.onClientRemoval();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) forget();
        super.remove(reason);
    }

    private void forget() {
        (level().isClientSide ? CLIENT : SERVER).values().removeIf(rope -> rope == this);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 4096.0D;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
