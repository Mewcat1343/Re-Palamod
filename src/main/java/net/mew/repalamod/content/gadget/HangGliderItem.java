package net.mew.repalamod.content.gadget;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A right click opens it, another closes it. Open and in hand, it glides through air and water, without fall damage; sneaking goes faster, and down faster. */
public class HangGliderItem extends Item {
    private static final String OPEN = "Open";

    public HangGliderItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!Profiles.of(level).is(Toggle.GADGETS)) return InteractionResultHolder.pass(stack);
        boolean open = !isOpen(stack);
        if (open) stack.getOrCreateTag().putBoolean(OPEN, true);
        else stack.removeTagKey(OPEN);
        player.playSound(SoundEvents.ARMOR_EQUIP_ELYTRA, 0.7F, open ? 1.2F : 0.8F);
        if (level.isClientSide) player.displayClientMessage(Component.translatable(open ? "message.repalamod.hang_glider.on" : "message.repalamod.hang_glider.off"), true);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static boolean isOpen(ItemStack stack) {
        return stack.getItem() instanceof HangGliderItem && stack.hasTag() && stack.getTag().getBoolean(OPEN);
    }

    /** Runs on both sides: the client moves its own player, the server forgets the fall. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!(entity instanceof Player player) || !isOpen(stack) || !inHand(player, stack)) return;
        if (!airborne(player) || player.getDeltaMovement().y >= 0.0D || !Profiles.of(level).is(Toggle.GADGETS)) return;
        player.resetFallDistance();
        boolean dive = player.isShiftKeyDown();
        double fall = dive ? -0.3D : -0.12D, push = dive ? 0.05D : 0.03D, max = dive ? 1.05D : 0.7D;
        Vec3 motion = player.getDeltaMovement(), look = player.getLookAngle();
        double x = motion.x + look.x * push, z = motion.z + look.z * push, speed = Math.sqrt(x * x + z * z);
        double brake = speed > max ? max / speed : 1.0D;
        player.setDeltaMovement(x * brake, Math.max(motion.y, fall), z * brake);
        if (!level.isClientSide && player.tickCount % 20 == 0) stack.hurtAndBreak(1, player, broken -> {});
    }

    /** Whether to draw the sail in the back of the player. Others come without their speed, so the way they fall tells. */
    public static boolean showsSail(@Nullable LivingEntity entity, ItemStack stack) {
        return isOpen(stack) && entity instanceof Player player && inHand(player, stack) && airborne(player) && player.getY() < player.yOld
                && Profiles.of(player.level()).is(Toggle.GLIDER_SAIL) && Profiles.of(player.level()).is(Toggle.GADGETS);
    }

    /** Opening it does not take it out of the hand. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean changedSlot) {
        return changedSlot || !before.is(after.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(isOpen(stack) ? "tooltip.repalamod.hang_glider.on" : "tooltip.repalamod.hang_glider.off").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.repalamod.hang_glider").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static boolean inHand(Player player, ItemStack stack) {
        return player.getMainHandItem() == stack || player.getOffhandItem() == stack;
    }

    private static boolean airborne(Player player) {
        return !player.onGround() && !player.isFallFlying() && !player.isPassenger() && !player.getAbilities().flying;
    }
}
