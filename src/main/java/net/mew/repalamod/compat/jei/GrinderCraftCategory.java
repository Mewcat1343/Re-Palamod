package net.mew.repalamod.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.grinder.GrindingRecipe;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class GrinderCraftCategory extends PaladiumCategory<GrindingRecipe> {
    static final RecipeType<GrindingRecipe> TYPE = RecipeType.create("repalamod", "grinder_craft", GrindingRecipe.class);

    GrinderCraftCategory(IGuiHelper gui) {
        super(gui, TYPE, Component.translatable("jei.repalamod.grinder.craft"), ModBlocks.GRINDER_BLOCK, 124, 64);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GrindingRecipe recipe, IFocusGroup focuses) {
        slot(builder, RecipeIngredientRole.CATALYST, 8, 6).addIngredients(recipe.pattern());
        slot(builder, RecipeIngredientRole.CATALYST, 8, 27).addItemStack(new ItemStack(ModItems.SOCKET.get()));
        slot(builder, RecipeIngredientRole.INPUT, 32, 17).addItemStack(new ItemStack(recipe.metal().ingot(), recipe.cost()));
        slot(builder, RecipeIngredientRole.OUTPUT, 98, 17).addItemStack(recipe.result());
    }

    @Override
    public void draw(GrindingRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        PaladiumGui.sprite(g, "arrow_right", 59, 16, 28, 18);
        PaladiumGui.label(g, Component.translatable("jei.repalamod.grinder.cost", recipe.cost()), 8, 53, PaladiumGui.MUTED);
    }
}
