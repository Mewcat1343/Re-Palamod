package net.mew.repalamod.content.treasure;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Tells a moderator what a block holds or how a creature is doing. Does nothing for the others, and changes nothing. */
public class ModeratorStickItem extends Item {
    private static final int LEVEL = 2;

    public ModeratorStickItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        if (!allowed(player)) return InteractionResult.FAIL;
        BlockPos pos = context.getClickedPos();
        BlockState state = player.level().getBlockState(pos);
        player.sendSystemMessage(Component.translatable("message.repalamod.moderator.block", state.getBlock().getName(), pos.toShortString()).withStyle(ChatFormatting.GOLD));
        BlockEntity entity = player.level().getBlockEntity(pos);
        if (entity != null) entity.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(items -> tellContent(player, items));
        return InteractionResult.SUCCESS;
    }

    private static void tellContent(ServerPlayer player, IItemHandler items) {
        int stacks = 0, count = 0;
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            stacks++;
            count += stack.getCount();
        }
        player.sendSystemMessage(Component.translatable("message.repalamod.moderator.content", count, stacks, items.getSlots()).withStyle(ChatFormatting.YELLOW));
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player user, LivingEntity target, InteractionHand hand) {
        if (!(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        if (!allowed(player)) return InteractionResult.FAIL;
        player.sendSystemMessage(Component.translatable("message.repalamod.moderator.creature", target.getDisplayName(), String.format("%.1f", target.getHealth()),
                String.format("%.1f", target.getMaxHealth()), target.getArmorValue(), target.getActiveEffects().size()).withStyle(ChatFormatting.GOLD));
        return InteractionResult.SUCCESS;
    }

    private static boolean allowed(ServerPlayer player) {
        if (player.hasPermissions(LEVEL)) return true;
        player.displayClientMessage(Component.translatable("message.repalamod.moderator.refused").withStyle(ChatFormatting.RED), true);
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
    }
}
