package net.mew.repalamod.ring;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class RingItem extends Item {
    public RingItem(RingSize size) {
        this(size, Rarity.COMMON);
    }

    public RingItem(RingSize size, Rarity rarity) {
        super(new Item.Properties().stacksTo(1).durability(size.durability).rarity(rarity));
    }

    @Override
    public int getEnchantmentValue() {
        return 15;
    }
}