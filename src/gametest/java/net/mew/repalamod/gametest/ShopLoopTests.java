package net.mew.repalamod.gametest;

import net.mew.repalamod.content.economy.ShopStock;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Nothing can be bought in the shop, worked on, and sold back with a profit. */
@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class ShopLoopTests {
    @GameTest(template = "empty")
    public static void theShopPrintsNoMoney(GameTestHelper helper) {
        Map<Item, Double> cost = new HashMap<>();
        Map<Item, String> way = new HashMap<>();
        for (var category : ShopStock.categories()) for (var entry : category.entries()) if (entry.buy() > 0) cost.put(entry.item(), (double) entry.buy());
        boolean changed = true;
        for (int round = 0; changed && round < 100; round++) {
            changed = false;
            for (Recipe<?> recipe : helper.getLevel().getServer().getRecipeManager().getRecipes()) {
                ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
                NonNullList<Ingredient> ingredients = recipe.getIngredients();
                if (result.isEmpty() || result.hasTag() || ingredients.stream().allMatch(Ingredient::isEmpty)) continue;
                double total = 0;
                for (Ingredient ingredient : ingredients) {
                    if (ingredient.isEmpty()) continue;
                    double best = Double.POSITIVE_INFINITY;
                    for (ItemStack each : ingredient.getItems()) {
                        double price = cost.getOrDefault(each.getItem(), Double.POSITIVE_INFINITY);
                        if (each.hasCraftingRemainingItem()) price -= cost.getOrDefault(each.getCraftingRemainingItem().getItem(), 0.0);
                        best = Math.min(best, Math.max(0, price));
                    }
                    total += best;
                }
                total /= result.getCount();
                if (total < cost.getOrDefault(result.getItem(), Double.POSITIVE_INFINITY) - 1e-6) {
                    cost.put(result.getItem(), total);
                    way.put(result.getItem(), recipe.getId().toString());
                    changed = true;
                }
            }
        }
        if (way.size() < 300) throw new GameTestAssertException("only " + way.size() + " items could be made from the shop: nothing was checked");
        List<String> loops = new ArrayList<>();
        for (var category : ShopStock.categories()) {
            for (var entry : category.entries()) {
                double price = cost.getOrDefault(entry.item(), Double.POSITIVE_INFINITY);
                if (entry.sell() > price) loops.add(entry.item() + " costs " + price + " by " + way.get(entry.item()) + ", sold for " + entry.sell());
            }
        }
        if (!loops.isEmpty()) throw new GameTestAssertException(String.join("; ", loops));
        helper.succeed();
    }
}
