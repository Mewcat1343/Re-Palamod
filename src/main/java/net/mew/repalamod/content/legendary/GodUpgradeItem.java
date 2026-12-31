package net.mew.repalamod.content.legendary;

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

/** Poured on the pickaxe of the gods with a right click in the inventory. */
public class GodUpgradeItem extends Item {
    private final GodPickaxeItem.Upgrade upgrade;

    public GodUpgradeItem(Properties properties, GodPickaxeItem.Upgrade upgrade) {
        super(properties);
        this.upgrade = upgrade;
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack potion, Slot slot, ClickAction action, Player player) {
        ItemStack pickaxe = slot.getItem();
        if (action != ClickAction.SECONDARY || !(pickaxe.getItem() instanceof GodPickaxeItem)) return false;
        if (slot.mayPickup(player) && GodPickaxeItem.add(pickaxe, upgrade)) {
            potion.shrink(1);
            slot.setChanged();
            player.playSound(SoundEvents.BREWING_STAND_BREW, 0.8F, 1.0F);
        } else {
            player.playSound(SoundEvents.VILLAGER_NO, 0.6F, 1.0F);
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.repalamod.god_upgrade", upgrade.level).withStyle(ChatFormatting.DARK_GRAY));
    }
}
