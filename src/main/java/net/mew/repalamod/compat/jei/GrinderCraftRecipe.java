package net.mew.repalamod.compat.jei;

import net.mew.repalamod.grinder.GrinderRecipes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record GrinderCraftRecipe(ItemStack pattern, int cost, List<ItemStack> ingots, List<ItemStack> outputs) {
    public static List<GrinderCraftRecipe> all() {
        List<GrinderCraftRecipe> list = new ArrayList<>();
        for (Map.Entry<String, GrinderRecipes.Recipe> entry : GrinderRecipes.all().entrySet()) {
            Item pattern = ForgeRegistries.ITEMS.getValue(new ResourceLocation("repalamod", entry.getKey()));
            if (pattern == null || pattern == Items.AIR) continue;
            GrinderRecipes.Recipe recipe = entry.getValue();

            List<ItemStack> outputs = new ArrayList<>();
            ItemStack paladium = GrinderRecipes.result(recipe, false);
            ItemStack green = GrinderRecipes.result(recipe, true);
            if (!paladium.isEmpty()) outputs.add(paladium);
            if (!green.isEmpty()) outputs.add(green);
            if (outputs.isEmpty()) continue;

            List<ItemStack> ingots = new ArrayList<>();
            addIngots(ingots, "paladium_ingot", recipe.cost());
            addIngots(ingots, "green_paladium_ingot", recipe.cost());
            list.add(new GrinderCraftRecipe(new ItemStack(pattern), recipe.cost(), ingots, outputs));
        }
        return list;
    }

    private static void addIngots(List<ItemStack> list, String path, int count) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("repalamod", path));
        if (item != null && item != Items.AIR) list.add(new ItemStack(item, count));
    }
}