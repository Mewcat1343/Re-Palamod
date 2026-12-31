package net.mew.repalamod.content.expedition;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Mephisto or Mammon, who sell in the dungeons. */
public class DungeonMerchantEntity extends PathfinderMob {
    private static final byte GREET = 100;
    private static final EntityDataAccessor<Boolean> MAMMON = SynchedEntityData.defineId(DungeonMerchantEntity.class, EntityDataSerializers.BOOLEAN);
    private int greeted = -1;

    public DungeonMerchantEntity(EntityType<? extends DungeonMerchantEntity> type, Level level) {
        super(type, level);
        setInvulnerable(true);
        setPersistenceRequired();
    }

    public boolean isMammon() {
        return entityData.get(MAMMON);
    }

    void name(boolean mammon) {
        entityData.set(MAMMON, mammon);
    }

    void greet() {
        level().broadcastEntityEvent(this, GREET);
    }

    /** On the client: the tick of the last customer, -1 before the first one. */
    public int greeted() {
        return greeted;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == GREET) greeted = tickCount;
        else super.handleEntityEvent(id);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 12.0F));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MAMMON, false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Mammon", isMammon());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        name(tag.getBoolean("Mammon"));
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}
}
