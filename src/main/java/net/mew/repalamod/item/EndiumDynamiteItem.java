package net.mew.repalamod.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class EndiumDynamiteItem extends DynamiteItem {

    public static final float TNT_MULTIPLIER = 10.0F;

    public EndiumDynamiteItem() {
        super(new Item.Properties().rarity(Rarity.RARE), TNT_POWER * TNT_MULTIPLIER, 0.0D);
    }
}