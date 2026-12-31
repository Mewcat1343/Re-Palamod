package net.mew.repalamod.content.rune;

import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Made better at the anvil with another of its tier, and merged with a piece of dungeon equipment in the Grinder. */
public class RuneItem extends Item {
    private final int tier;

    public RuneItem(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
    }

    public static ItemStack of(Rune rune) {
        ItemStack stack = new ItemStack(List.of(ModItems.COMMON_RUNE, ModItems.RARE_RUNE, ModItems.EPIC_RUNE, ModItems.LEGENDARY_RUNE).get(rune.tier() - 1).get());
        rune.write(stack);
        return stack;
    }

    /** Whether it was crafted, found or given, its statistics are drawn when a player holds it. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && Rune.of(stack) == null) Rune.draw(tier, level.random).write(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        Rune rune = Rune.of(stack);
        lines.add(Component.translatable("tooltip.repalamod.rune.tier", tier).withStyle(Runes.COLORS[tier - 1]));
        if (rune != null) lines.addAll(Runes.lines(rune));
        else lines.add(Component.translatable("tooltip.repalamod.rune.unknown").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.repalamod.rune").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public Component getName(ItemStack stack) {
        return super.getName(stack).copy().withStyle(Runes.COLORS[tier - 1]);
    }
}
