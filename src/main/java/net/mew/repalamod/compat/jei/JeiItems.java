package net.mew.repalamod.compat.jei;

import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.world.item.ItemStack;

final class JeiItems {
    private JeiItems() {}

    static ItemStack frame() {
        return new ItemStack(ModBlocks.GRINDER_FRAME_BLOCK.get());
    }

    static ItemStack casing() {
        return new ItemStack(ModBlocks.GRINDER_CASING_BLOCK.get());
    }

    static ItemStack grinder() {
        return new ItemStack(ModBlocks.GRINDER_BLOCK.get());
    }
}
