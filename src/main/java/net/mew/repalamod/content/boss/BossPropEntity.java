package net.mew.repalamod.content.boss;

import net.mew.repalamod.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** What a guardian makes come out of the ground. Only to be seen: the guardian hurts by itself. */
public class BossPropEntity extends Entity {
    public enum Kind {
        DRILL(40), PLANT(80);

        public final int ticks;

        Kind(int ticks) {
            this.ticks = ticks;
        }
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(BossPropEntity.class, EntityDataSerializers.INT);

    public BossPropEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static void show(ServerLevel level, Kind kind, Vec3 place, float turn) {
        BossPropEntity prop = ModEntities.BOSS_PROP.get().create(level);
        if (prop == null) return;
        prop.entityData.set(KIND, kind.ordinal());
        prop.moveTo(place.x, place.y, place.z, turn, 0.0F);
        level.addFreshEntity(prop);
    }

    public Kind kind() {
        return Kind.values()[Math.floorMod(entityData.get(KIND), Kind.values().length)];
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= kind().ticks) discard();
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
