package net.mew.repalamod.content.tool;

import net.mew.repalamod.content.modifier.Modifiers;
import net.mew.repalamod.material.RecentStats;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A sword whose durability depends on the profile. Broadswords also take modifiers. */
public class ModSwordItem extends SwordItem {
    public ModSwordItem(Tier tier, int attackDamage, float attackSpeed, Properties properties) {
        super(tier, attackDamage, attackSpeed, properties);
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return RecentStats.durability(this, super.getMaxDamage(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        if (Modifiers.isTool(stack)) Modifiers.tooltip(stack, lines);
    }
}
