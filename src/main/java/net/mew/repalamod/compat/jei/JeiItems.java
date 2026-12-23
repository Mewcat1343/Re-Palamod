package net.mew.repalamod.compat.jei;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

final class JeiItems {
    private JeiItems() {}

    static ItemStack first(String... paths) {
        for (String path : paths) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("repalamod", path));
            if (item != null && item != Items.AIR) return new ItemStack(item);
        }
        return new ItemStack(Items.BARRIER);
    }

    static ItemStack frame() { return first("Grinder Frame Block", "Grinder Frame"); }
    static ItemStack casing() { return first("Grinder Casing Block", "Grinder Casing"); }
    static ItemStack grinder() { return first("Grinder Block"); }
}