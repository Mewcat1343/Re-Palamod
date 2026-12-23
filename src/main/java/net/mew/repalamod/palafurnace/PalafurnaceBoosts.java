package net.mew.repalamod.palafurnace;

import net.mew.repalamod.init.RepalamodModItems;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class PalafurnaceBoosts {

    public static final double UPGRADE_SPEED = 2.0D;
    public static final int COAL_BURN_TIME = 1600;

    public static double coalBoost(ItemStack stack) {
        Item item = stack.getItem();
        if (item == RepalamodModItems.GOLDMIXED_COAL.get()) {
            return 1.3D;
        }
        if (item == RepalamodModItems.AMETHYST_COAL.get()) {
            return 1.5D;
        }
        if (item == RepalamodModItems.TITANE_COAL.get()) {
            return 2.0D;
        }
        if (item == RepalamodModItems.PALADIUM_COAL.get()) {
            return 2.5D;
        }
        return 1.0D;
    }

    public static boolean isMixedCoal(ItemStack stack) {
        return coalBoost(stack) > 1.0D;
    }

    private PalafurnaceBoosts() {
    }
}