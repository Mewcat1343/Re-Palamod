package net.mew.repalamod.content.ring;

import net.mew.repalamod.material.RecentStats;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

public class RingItem extends Item {
    private final RingSize size;

    public RingItem(RingSize size) {
        this(size, Rarity.COMMON);
    }

    public RingItem(RingSize size, Rarity rarity) {
        super(new Item.Properties().stacksTo(1).durability(size.durability).rarity(rarity));
        this.size = size;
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
