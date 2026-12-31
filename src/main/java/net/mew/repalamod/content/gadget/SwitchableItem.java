package net.mew.repalamod.content.gadget;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Works from the inventory once switched on with a right click. It shines while it is on. */
public class SwitchableItem extends Item {
    private static final String ON = "On";

    public SwitchableItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static boolean isOn(ItemStack stack) {
        return stack.getItem() instanceof SwitchableItem && stack.hasTag() && stack.getTag().getBoolean(ON);
    }

    public static void set(ItemStack stack, boolean on) {
        stack.getOrCreateTag().putBoolean(ON, on);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            set(stack, !isOn(stack));
            player.displayClientMessage(state(stack), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isOn(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(state(stack));
        lines.add(Component.translatable(getDescriptionId() + ".help").withStyle(ChatFormatting.GRAY));
    }

    private static Component state(ItemStack stack) {
        return isOn(stack) ? Component.translatable("tooltip.repalamod.on").withStyle(ChatFormatting.GREEN)
                : Component.translatable("tooltip.repalamod.off").withStyle(ChatFormatting.RED);
    }
}
