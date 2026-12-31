package net.mew.repalamod.content.grinder;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Looks up the Grinder recipes loaded from the data packs. */
public final class GrinderRecipes {
    private GrinderRecipes() {}

    public static List<GrindingRecipe> grinding(Level level) {
        return level.getRecipeManager().getAllRecipesFor(GrinderRegistry.GRINDING.get());
    }

    public static List<GrinderAssemblyRecipe> assembly(Level level) {
        return level.getRecipeManager().getAllRecipesFor(GrinderRegistry.ASSEMBLY.get());
    }

    public static boolean isPattern(Level level, ItemStack stack) {
        return grinding(level).stream().anyMatch(recipe -> recipe.pattern().test(stack));
    }

    public static boolean isHead(Level level, ItemStack stack) {
        return assembly(level).stream().anyMatch(recipe -> recipe.head().test(stack));
    }

    public static boolean isHandle(Level level, ItemStack stack) {
        return assembly(level).stream().anyMatch(recipe -> recipe.handle().test(stack));
    }

    @Nullable
    public static GrindingRecipe grinding(Level level, ItemStack pattern, @Nullable GrinderMetal metal) {
        if (pattern.isEmpty() || metal == null) return null;
        for (GrindingRecipe recipe : grinding(level)) {
            if (recipe.metal() == metal && recipe.pattern().test(pattern)) return recipe;
        }
        return null;
    }

    public static ItemStack assemble(Level level, ItemStack head, ItemStack handle) {
        for (GrinderAssemblyRecipe recipe : assembly(level)) {
            if (recipe.head().test(head) && recipe.handle().test(handle)) return recipe.result().copy();
        }
        return ItemStack.EMPTY;
    }
}
