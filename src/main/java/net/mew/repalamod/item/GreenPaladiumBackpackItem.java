package net.mew.repalamod.item;

import net.mew.repalamod.backpack.BackpackItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class GreenPaladiumBackpackItem extends BackpackItem {
    public GreenPaladiumBackpackItem() {
        super(new Item.Properties().rarity(Rarity.UNCOMMON), 72, 2, 0x37D45A);
    }
}