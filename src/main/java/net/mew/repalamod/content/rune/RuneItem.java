package net.mew.repalamod.content.rune;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Taken with the mouse and set with a right click on an equipment of the inventory. */
public class RuneItem extends Item {
    private final int quality;

    public RuneItem(Properties properties, int quality) {
        super(properties);
        this.quality = quality;
    }

    /** Only the server draws: its answer replaces what the client shows. */
    @Override
    public boolean overrideStackedOnOther(ItemStack rune, Slot slot, ClickAction action, Player player) {
        ItemStack gear = slot.getItem();
        if (action != ClickAction.SECONDARY || RuneStat.Gear.of(gear) == null) return false;
        if (!slot.mayPickup(player) || !slot.mayPlace(gear) || !Runes.canAdd(gear) || !Profiles.of(player.level()).is(Toggle.RUNES)) {
            player.playSound(SoundEvents.VILLAGER_NO, 0.6F, 1.0F);
            return true;
        }
        player.playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 0.8F, 1.4F);
        if (player.level().isClientSide) return true;
        Runes.add(gear, quality, player.getRandom());
        rune.shrink(1);
        slot.setChanged();
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.repalamod.rune").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.repalamod.rune.random", Runes.MAX).withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public Component getName(ItemStack stack) {
        return super.getName(stack).copy().withStyle(Runes.COLORS[quality]);
    }
}
