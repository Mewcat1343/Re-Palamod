package net.mew.repalamod.content.grapple;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A click throws the rope, another lets it go. */
public class GrappleItem extends Item {
    final boolean web;

    public GrappleItem(Properties properties, boolean web) {
        super(properties);
        this.web = web;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!Profiles.of(level).is(Toggle.GADGETS)) {
            player.displayClientMessage(Component.translatable("message.repalamod.disabled").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        GrappleEntity rope = GrappleEntity.of(player);
        if (rope != null) {
            rope.discard();
            if (rope.isWeb() == web) return InteractionResultHolder.consume(stack);
        }
        level.addFreshEntity(new GrappleEntity(level, player, web));
        level.playSound(null, player.blockPosition(), web ? SoundEvents.SPIDER_AMBIENT : SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.6F, web ? 1.8F : 0.7F);
        stack.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(hand));
        return InteractionResultHolder.consume(stack);
    }

    /** For the pictures: 1 while the rope of this item is out. */
    public static float pulling(ItemStack stack, @Nullable LivingEntity holder) {
        if (!(holder instanceof Player player) || !(stack.getItem() instanceof GrappleItem item) || player.getMainHandItem() != stack && player.getOffhandItem() != stack) return 0.0F;
        GrappleEntity rope = GrappleEntity.of(player);
        return rope != null && rope.isWeb() == item.web ? rope.isHooked() ? 1.0F : 0.5F : 0.0F;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
    }
}
