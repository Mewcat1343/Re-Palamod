package net.mew.repalamod.content.mount;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Worn by a Dancarok, which cannot dig without it. */
public class HornItem extends Item {
    /** Side of the hole, and speed of the pickaxe of the same metal. */
    public final int size;
    public final float speed;
    /** How much faster obsidian goes. */
    final int obsidian;
    public final String metal;

    public HornItem(Properties properties, String metal, int size, float speed, int obsidian) {
        super(properties);
        this.metal = metal;
        this.size = size;
        this.speed = speed;
        this.obsidian = obsidian;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("mount.repalamod.horn", size, size).withStyle(ChatFormatting.GRAY));
    }
}
