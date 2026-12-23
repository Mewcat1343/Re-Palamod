package net.mew.repalamod.compat.jei;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class GrinderCraftCategory implements IRecipeCategory<GrinderCraftRecipe> {
    public static final RecipeType<GrinderCraftRecipe> TYPE =
            RecipeType.create("repalamod", "grinder_craft", GrinderCraftRecipe.class);

    private final IDrawable background;
    private final IDrawable icon;

    public GrinderCraftCategory(IGuiHelper gui) {
        this.background = gui.createBlankDrawable(110, 62);
        this.icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, JeiItems.grinder());
    }

    @Override
    public RecipeType<GrinderCraftRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.repalamod.grinder.craft");
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GrinderCraftRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 8, 4).addItemStack(recipe.pattern());
        builder.addSlot(RecipeIngredientRole.INPUT, 8, 26).addItemStacks(recipe.ingots());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 84, 15).addItemStacks(recipe.outputs());
    }

    @Override
    public void draw(GrinderCraftRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
        for (int c = 0; c < 24; c++) {
            int half = c < 16 ? 2 : 8 - (c - 16);
            g.fill(40 + c, 24 - half, 41 + c, 24 + half, 0xFF8B8B8B);
        }
        g.drawString(Minecraft.getInstance().font,
                Component.translatable("jei.repalamod.grinder.cost", recipe.cost()), 8, 50, 0xFF555555, false);
    }
}