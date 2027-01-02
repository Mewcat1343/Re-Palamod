package net.mew.repalamod.content.alignment;

import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;
import net.minecraft.world.item.Item;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** The two camps of the tenth version of Paladium. */
public enum Alignment {
    ORDER(0xFFF0A63C, ChatFormatting.GOLD, BossEvent.BossBarColor.YELLOW),
    CHAOS(0xFF56D62B, ChatFormatting.GREEN, BossEvent.BossBarColor.GREEN);

    public final int color;
    public final ChatFormatting style;
    public final BossEvent.BossBarColor bar;

    Alignment(int color, ChatFormatting style, BossEvent.BossBarColor bar) {
        this.color = color;
        this.style = style;
        this.bar = bar;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable("alignment.repalamod." + id()).withStyle(style);
    }

    public Alignment other() {
        return this == ORDER ? CHAOS : ORDER;
    }

    public Item shard() {
        return (this == ORDER ? ModItems.ORDER_NEXUS_SHARD : ModItems.CHAOS_NEXUS_SHARD).get();
    }

    @Nullable
    public static Alignment of(long number) {
        return number < 0 || number >= values().length ? null : values()[(int) number];
    }
}
