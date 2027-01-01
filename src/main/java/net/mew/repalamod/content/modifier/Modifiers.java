package net.mew.repalamod.content.modifier;

import net.mew.repalamod.registry.ModTags;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.List;

public final class Modifiers {
    /** The hammers and the excavators only take enchantments with the content of Paladium Bedrock. */
    static boolean enchants() {
        return net.mew.repalamod.profile.Profiles.current().is(net.mew.repalamod.profile.Toggle.BEDROCK_CONTENT);
    }

    public static final int BASE_SLOTS = 3, MAX_SLOTS = 5;
    public static final int SPEED_LEVELS_PER_MODIFIER = 2;
    private static final String ROOT = "repalamod_modifiers";

    private Modifiers() {}

    public static boolean isTool(ItemStack stack) {
        return stack.is(ModTags.HAMMERS) || stack.is(ModTags.EXCAVATORS) || stack.is(ModTags.BROADSWORDS);
    }

    public static int count(ItemStack stack, Modifier modifier) {
        CompoundTag tag = stack.getTagElement(ROOT);
        return tag == null ? 0 : tag.getInt(modifier.id());
    }

    public static int slots(ItemStack stack) {
        return Math.min(MAX_SLOTS, BASE_SLOTS + count(stack, Modifier.MORE_UPGRADE));
    }

    public static int used(ItemStack stack) {
        int total = 0;
        for (Modifier modifier : Modifier.values()) {
            if (!modifier.expandsSlots()) total += count(stack, modifier);
        }
        return total;
    }

    public static boolean canAdd(ItemStack tool, Modifier modifier) {
        if (!isTool(tool) || !modifier.fits(tool) || count(tool, modifier) >= modifier.max) return false;
        return modifier.expandsSlots() ? slots(tool) < MAX_SLOTS : used(tool) < slots(tool);
    }

    public static void add(ItemStack tool, Modifier modifier) {
        CompoundTag tag = tool.getOrCreateTagElement(ROOT);
        tag.putInt(modifier.id(), tag.getInt(modifier.id()) + 1);
    }

    public static int level(ItemStack stack, Enchantment enchantment, int base) {
        if (enchantment == Enchantments.BLOCK_FORTUNE) return base + count(stack, Modifier.FORTUNE);
        if (enchantment == Enchantments.BLOCK_EFFICIENCY) return base + count(stack, Modifier.SPEED) * SPEED_LEVELS_PER_MODIFIER;
        if (enchantment == Enchantments.MENDING) return base + (count(stack, Modifier.AUTOREPAIR) > 0 ? 1 : 0);
        return base;
    }

    public static void tooltip(ItemStack stack, List<Component> lines) {
        lines.add(Component.translatable("tooltip.repalamod.modifiers", used(stack), slots(stack)).withStyle(ChatFormatting.GRAY));
        for (Modifier modifier : Modifier.values()) {
            int count = count(stack, modifier);
            if (count > 0 && !modifier.expandsSlots()) {
                lines.add(Component.literal(" ").append(modifier.displayName()).append(count > 1 ? " x" + count : "")
                        .withStyle(ChatFormatting.BLUE));
            }
        }
    }
}
