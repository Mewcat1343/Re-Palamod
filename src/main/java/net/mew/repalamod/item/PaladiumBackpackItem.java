package net.mew.repalamod.item;

import net.mew.repalamod.backpack.BackpackItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class PaladiumBackpackItem extends BackpackItem {
    public PaladiumBackpackItem() {
        super(new Item.Properties().rarity(Rarity.UNCOMMON), 54, 1, 0xFF8A1F);
    }
}