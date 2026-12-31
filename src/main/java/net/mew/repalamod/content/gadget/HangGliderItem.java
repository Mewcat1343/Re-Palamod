package net.mew.repalamod.content.gadget;

import net.mew.repalamod.client.gadget.GliderLayer;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/** Held in either hand while falling: a slow glide in the direction the player looks. */
public class HangGliderItem extends Item {
    private static final double FALL_SPEED = -0.12D, PUSH = 0.03D, MAX_SPEED = 0.7D;

    public HangGliderItem(Properties properties) {
        super(properties);
    }

    /** Runs on both sides: the client moves its own player, the server forgets the fall. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!(entity instanceof Player player) || player.getMainHandItem() != stack && player.getOffhandItem() != stack) return;
        if (!gliding(player) || !Profiles.of(level).is(Toggle.GADGETS)) return;
        player.resetFallDistance();
        Vec3 motion = player.getDeltaMovement(), look = player.getLookAngle();
        double x = motion.x + look.x * PUSH, z = motion.z + look.z * PUSH, speed = Math.sqrt(x * x + z * z);
        double brake = speed > MAX_SPEED ? MAX_SPEED / speed : 1.0D;
        player.setDeltaMovement(x * brake, Math.max(motion.y, FALL_SPEED), z * brake);
        if (!level.isClientSide && player.tickCount % 20 == 0) stack.hurtAndBreak(1, player, broken -> {});
    }

    /** For the pictures: other players come without their speed, so the way they fall tells. */
    public static boolean isOpen(@Nullable LivingEntity entity, ItemStack stack) {
        return stack.getItem() instanceof HangGliderItem && entity instanceof Player player && (player.getMainHandItem() == stack || player.getOffhandItem() == stack) && !player.onGround()
                && player.getY() < player.yOld && !player.isInWater() && !player.isFallFlying() && !player.isPassenger() && !player.getAbilities().flying && !player.isShiftKeyDown()
                && Profiles.of(player.level()).is(Toggle.GADGETS);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(GliderLayer.EXTENSION);
    }

    private static boolean gliding(Player player) {
        return !player.onGround() && player.getDeltaMovement().y < 0.0D && !player.isInWater() && !player.isFallFlying()
                && !player.isPassenger() && !player.getAbilities().flying && !player.isShiftKeyDown();
    }
}
