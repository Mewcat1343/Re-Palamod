package net.mew.repalamod.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.grinder.GrinderAssemblyRecipe;
import net.mew.repalamod.content.grinder.GrinderBlockEntity;
import net.mew.repalamod.content.grinder.GrinderMetal;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;

final class GrinderAssemblyCategory extends PaladiumCategory<GrinderAssemblyRecipe> {
    static final RecipeType<GrinderAssemblyRecipe> TYPE = RecipeType.create("repalamod", "grinder_assembly", GrinderAssemblyRecipe.class);

    GrinderAssemblyCategory(IGuiHelper gui) {
        super(gui, TYPE, Component.translatable("jei.repalamod.grinder.assembly"), ModBlocks.GRINDER_BLOCK, 124, 50);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GrinderAssemblyRecipe recipe, IFocusGroup focuses) {
        slot(builder, RecipeIngredientRole.INPUT, 8, 6).addIngredients(recipe.head());
        slot(builder, RecipeIngredientRole.INPUT, 8, 27).addIngredients(recipe.handle());
        slot(builder, RecipeIngredientRole.INPUT, 32, 17).addItemStacks(Arrays.stream(GrinderMetal.values())
                .map(metal -> new ItemStack(metal.ingot(), GrinderBlockEntity.ASSEMBLY_COST)).toList());
        slot(builder, RecipeIngredientRole.OUTPUT, 98, 17).addItemStack(recipe.result());
    }

    @Override
    public void draw(GrinderAssemblyRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        PaladiumGui.sprite(g, "arrow_right", 59, 16, 28, 18);
    }
}
