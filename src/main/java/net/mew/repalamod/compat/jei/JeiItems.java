package net.mew.repalamod.compat.jei;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

final class JeiItems {
    private JeiItems() {}

    private static ItemStack item(String path) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("repalamod", path));
        return new ItemStack(item == null || item == Items.AIR ? Items.BARRIER : item);
    }

    static ItemStack frame() { return item("grinder_frame_block"); }
    static ItemStack casing() { return item("grinder_casing_block"); }
    static ItemStack grinder() { return item("grinder_block"); }
}