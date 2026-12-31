package net.mew.repalamod.content.drawer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Put in a drawer, it makes room for that many more stacks. */
public class DrawerUpgradeItem extends Item {
    public final int stacks;

    public DrawerUpgradeItem(Properties properties, int stacks) {
        super(properties);
        this.stacks = stacks;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.repalamod.drawer_upgrade", stacks).withStyle(ChatFormatting.GRAY));
    }
}
