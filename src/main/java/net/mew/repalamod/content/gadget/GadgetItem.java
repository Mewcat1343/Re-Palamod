package net.mew.repalamod.content.gadget;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Does something on a right click, then rests. */
public class GadgetItem extends Item {
    @FunctionalInterface
    public interface Action {
        /** Returns false when nothing happened: nothing is then spent. */
        boolean use(ServerPlayer player, ItemStack stack);
    }

    private final int cooldownTicks;
    private final boolean consumed;
    private final Action action;

    public GadgetItem(Properties properties, int cooldownTicks, boolean consumed, Action action) {
        super(properties);
        this.cooldownTicks = cooldownTicks;
        this.consumed = consumed;
        this.action = action;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!Profiles.of(level).is(Toggle.GADGETS)) {
            player.displayClientMessage(Component.translatable("message.repalamod.disabled").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.success(stack);
        if (!action.use(serverPlayer, stack)) return InteractionResultHolder.fail(stack);
        if (cooldownTicks > 0) player.getCooldowns().addCooldown(this, cooldownTicks);
        if (consumed && !player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
    }
}
