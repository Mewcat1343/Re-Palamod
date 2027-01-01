package net.mew.repalamod.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.mew.repalamod.content.machine.CrusherBlockEntity;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class CrusherCategory extends PaladiumCategory<CrusherBlockEntity.Line> {
    static final RecipeType<CrusherBlockEntity.Line> TYPE = RecipeType.create("repalamod", "crusher", CrusherBlockEntity.Line.class);

    CrusherCategory(IGuiHelper gui) {
        super(gui, TYPE, Component.translatable("jei.repalamod.crusher"), ModBlocks.CRUSHER, 156, 74);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, CrusherBlockEntity.Line line, IFocusGroup focuses) {
        slot(builder, RecipeIngredientRole.INPUT, 10, 14).addItemStack(new ItemStack(line.fruit.get(), CrusherBlockEntity.FRUITS));
        slot(builder, RecipeIngredientRole.INPUT, 46, 14).addItemStack(new ItemStack(line.coal.get()));
        slot(builder, RecipeIngredientRole.OUTPUT, 118, 14).addItemStack(new ItemStack(line.result.get()));
    }

    @Override
    public void draw(CrusherBlockEntity.Line line, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        Component[] steps = {Component.translatable("jei.repalamod.crusher.fruit"), Component.translatable("jei.repalamod.crusher.coal"), Component.translatable("jei.repalamod.crusher.metal")};
        for (int i = 0; i < 3; i++) text(g, steps[i], 3 + i * 36 + (i == 2 ? 30 : 0), 2, i == 2 ? 46 : 32, i == 2 ? GREEN : GREY);
        g.drawString(Minecraft.getInstance().font, "+", 33, 18, GREY, false);
        arrowRight(g, 76, 14);
        text(g, Component.translatable("jei.repalamod.crusher.count", CrusherBlockEntity.FRUITS, line.fruit.get().getDescription()), 3, 38, 150, GREY);
        text(g, Component.translatable("jei.repalamod.crusher.same", line.coal.get().getDescription()), 3, 50, 150, GREY);
        text(g, Component.translatable("jei.repalamod.crusher.time", CrusherBlockEntity.FRUITS), 3, 62, 150, GREY);
    }
}
