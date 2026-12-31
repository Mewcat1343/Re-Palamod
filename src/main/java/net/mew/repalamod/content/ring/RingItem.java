package net.mew.repalamod.content.ring;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.Details;
import net.mew.repalamod.material.RecentStats;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Gives its durability to the armour and to the held items made of its metal, wherever {@link RingRepair} finds it. */
public class RingItem extends Item {
    private final RingSize size;
    private final String metal;

    public RingItem(RingSize size, Rarity rarity, String metal) {
        super(new Item.Properties().stacksTo(1).durability(size.durability).rarity(rarity));
        this.size = size;
        this.metal = metal;
    }

    /** Whether the ingot of this ring would repair the item on an anvil. */
    public boolean mends(ItemStack target) {
        Item ingot = ForgeRegistries.ITEMS.getValue(RepalamodMod.id(metal + "_ingot"));
        return target.isDamaged() && !(target.getItem() instanceof RingItem) && target.getItem().isValidRepairItem(target, new ItemStack(ingot));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Details.line("tooltip.repalamod.ring"));
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return RecentStats.on() ? size.recentDurability : size.durability;
    }

    @Override
    public int getEnchantmentValue() {
        return 15;
    }
}
