package net.mew.repalamod.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.machine.CobblebreakerBlockEntity;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.Tags;

/** One page: what may come out of cobblestone, the most common first. */
final class CobblebreakerCategory extends PaladiumCategory<CobblebreakerCategory.Page> {
    record Page() {}

    static final RecipeType<Page> TYPE = RecipeType.create("repalamod", "cobblebreaker", Page.class);

    CobblebreakerCategory(IGuiHelper gui) {
        super(gui, TYPE, Component.translatable("jei.repalamod.cobblebreaker"), ModBlocks.COBBLEBREAKER, 124, 70);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Page page, IFocusGroup focuses) {
        slot(builder, RecipeIngredientRole.INPUT, 54, 5).addIngredients(Ingredient.of(Tags.Items.COBBLESTONE));
        for (int i = 0; i < CobblebreakerBlockEntity.PARTICLES.size(); i++) {
            slot(builder, RecipeIngredientRole.OUTPUT, 9 + i * 18, 48).addItemStack(new ItemStack(CobblebreakerBlockEntity.PARTICLES.get(i).get()));
        }
    }

    @Override
    public void draw(Page page, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        PaladiumGui.sprite(g, "arrow_down", 53, 25, 18, 21);
    }
}
