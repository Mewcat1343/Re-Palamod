package net.mew.repalamod.item;

import net.mew.repalamod.backpack.BackpackItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class EndiumBackpackItem extends BackpackItem {
    public EndiumBackpackItem() {
        super(new Item.Properties().rarity(Rarity.RARE), 81, 2, 0x7A5CFF);
    }
}