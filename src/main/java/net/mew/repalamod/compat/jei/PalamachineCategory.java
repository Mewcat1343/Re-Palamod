package net.mew.repalamod.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.machine.PalamachineMenu;
import net.mew.repalamod.content.machine.PalamachineRecipe;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;

final class PalamachineCategory extends PaladiumCategory<PalamachineRecipe> {
    static final RecipeType<PalamachineRecipe> TYPE = RecipeType.create("repalamod", "palamachine", PalamachineRecipe.class);
    private static final int WIDTH = 120, HEIGHT = 96, CENTER_X = WIDTH / 2, CENTER_Y = 48;

    PalamachineCategory(IGuiHelper gui) {
        super(gui, TYPE, ModBlocks.PALAMACHINE.get().getName(), ModBlocks.PALAMACHINE, WIDTH, HEIGHT);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, PalamachineRecipe recipe, IFocusGroup focuses) {
        for (int i = 0; i < PalamachineRecipe.INGREDIENTS; i++) {
            var slot = slot(builder, RecipeIngredientRole.INPUT, CENTER_X + PalamachineMenu.AROUND[i][0] - 8, CENTER_Y + PalamachineMenu.AROUND[i][1] - 8);
            if (i == 0 && recipe.repair()) slot.addItemStacks(Arrays.stream(recipe.ingredients().get(0).getItems()).map(PalamachineCategory::worn).toList());
            else slot.addIngredients(recipe.ingredients().get(i));
        }
        slot(builder, RecipeIngredientRole.OUTPUT, CENTER_X - 8, CENTER_Y - 8).addItemStack(recipe.result());
    }

    private static ItemStack worn(ItemStack stack) {
        ItemStack worn = stack.copy();
        worn.setDamageValue(worn.getMaxDamage() * 3 / 4);
        return worn;
    }

    @Override
    public void draw(PalamachineRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        int corner = PalamachineMenu.CIRCLE / 2;
        PaladiumGui.sprite(g, "circle_empty", CENTER_X - corner, CENTER_Y - corner, PalamachineMenu.CIRCLE, PalamachineMenu.CIRCLE);
        if (recipe.repair()) PaladiumGui.label(g, Component.translatable("jei.repalamod.palamachine.repair"), 4, 4, PaladiumGui.RED);
    }
}
