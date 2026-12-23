package net.mew.repalamod.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class BigDynamiteItem extends DynamiteItem {

    public BigDynamiteItem() {
        super(new Item.Properties().rarity(Rarity.UNCOMMON), TNT_POWER, 1.5D);
    }
}