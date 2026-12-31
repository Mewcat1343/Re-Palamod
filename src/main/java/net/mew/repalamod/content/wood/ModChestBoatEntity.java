package net.mew.repalamod.content.wood;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;

/** The vanilla boat with a chest, in the wood of one of our trees. */
public class ModChestBoatEntity extends ChestBoat {
    private static final EntityDataAccessor<String> WOOD = SynchedEntityData.defineId(ModChestBoatEntity.class, EntityDataSerializers.STRING);

    public ModChestBoatEntity(EntityType<? extends ModChestBoatEntity> type, Level level) {
        super(type, level);
    }

    ModChestBoatEntity(Level level, double x, double y, double z, String wood) {
        this(ModEntities.CHEST_BOAT.get(), level);
        setPos(x, y, z);
        xo = x;
        yo = y;
        zo = z;
        entityData.set(WOOD, wood);
    }

    public String wood() {
        return entityData.get(WOOD);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(WOOD, "maple");
    }

    @Override
    public Item getDropItem() {
        Item boat = ForgeRegistries.ITEMS.getValue(RepalamodMod.id(wood() + "_chest_boat"));
        return boat == null || boat == Items.AIR ? Items.OAK_CHEST_BOAT : boat;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Wood", wood());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // the name becomes the one of a texture
        if (tag.getString("Wood").matches("[a-z_]+")) entityData.set(WOOD, tag.getString("Wood"));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
