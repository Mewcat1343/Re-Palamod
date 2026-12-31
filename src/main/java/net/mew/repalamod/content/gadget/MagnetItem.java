package net.mew.repalamod.content.gadget;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Pulls the items lying around towards the player who carries it. */
public class MagnetItem extends SwitchableItem {
    private static final double RANGE = 6.0D;

    public MagnetItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !isOn(stack) || !(entity instanceof Player player) || player.isSpectator() || player.isShiftKeyDown()) return;
        if (entity.tickCount % 2 != 0 || !Profiles.server().is(Toggle.GADGETS)) return;
        Vec3 target = player.position().add(0.0D, 0.5D, 0.0D);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(RANGE))) {
            // An item just thrown, or reserved for someone else, is left alone.
            if (item.hasPickUpDelay() || item.getPersistentData().getBoolean("PreventRemoteMovement")) continue;
            Vec3 way = target.subtract(item.position());
            if (way.lengthSqr() < 1.0D) continue;
            item.setDeltaMovement(way.normalize().scale(0.45D));
            item.hurtMarked = true;
        }
    }
}
