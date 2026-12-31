package net.mew.repalamod.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.machine.CrusherBlockEntity;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class CrusherCategory extends PaladiumCategory<CrusherBlockEntity.Line> {
    static final RecipeType<CrusherBlockEntity.Line> TYPE = RecipeType.create("repalamod", "crusher", CrusherBlockEntity.Line.class);

    CrusherCategory(IGuiHelper gui) {
        super(gui, TYPE, Component.translatable("jei.repalamod.crusher"), ModBlocks.CRUSHER, 124, 50);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, CrusherBlockEntity.Line line, IFocusGroup focuses) {
        slot(builder, RecipeIngredientRole.INPUT, 14, 6).addItemStack(new ItemStack(line.fruit.get(), CrusherBlockEntity.FRUITS));
        slot(builder, RecipeIngredientRole.INPUT, 14, 27).addItemStack(new ItemStack(line.coal.get()));
        slot(builder, RecipeIngredientRole.OUTPUT, 92, 17).addItemStack(new ItemStack(line.result.get()));
    }

    @Override
    public void draw(CrusherBlockEntity.Line line, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        PaladiumGui.sprite(g, "arrow_right", 47, 16, 28, 18);
    }
}
