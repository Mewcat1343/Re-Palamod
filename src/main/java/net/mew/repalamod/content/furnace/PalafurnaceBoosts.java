package net.mew.repalamod.content.furnace;

import net.mew.repalamod.registry.ModItems;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class PalafurnaceBoosts {

    public static final double UPGRADE_SPEED = 2.0D;

    public static double coalBoost(ItemStack stack) {
        Item item = stack.getItem();
        if (item == ModItems.GOLD_MIXED_COAL.get()) {
            return 1.3D;
        }
        if (item == ModItems.AMETHYST_COAL.get()) {
            return 1.5D;
        }
        if (item == ModItems.TITANE_COAL.get()) {
            return 2.0D;
        }
        if (item == ModItems.PALADIUM_COAL.get()) {
            return 2.5D;
        }
        return 1.0D;
    }

    private PalafurnaceBoosts() {
    }
}
