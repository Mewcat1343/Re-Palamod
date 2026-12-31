package net.mew.repalamod.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class GrinderStructureCategory extends PaladiumCategory<GrinderStructureRecipe> {
    static final RecipeType<GrinderStructureRecipe> TYPE = RecipeType.create("repalamod", "grinder_structure", GrinderStructureRecipe.class);

    private static final int[] LAYER_X = {4, 68, 132};
    private static final String[] LAYER_KEYS = {"bottom", "middle", "top"};
    private static final int[] LEGEND_X = {12, 61, 110, 157};
    private static final String[] LEGEND_KEYS = {"frame", "casing", "lava", "grinder"};

    GrinderStructureCategory(IGuiHelper gui) {
        super(gui, TYPE, Component.translatable("jei.repalamod.grinder.structure"), ModBlocks.GRINDER_BLOCK, 190, 112);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GrinderStructureRecipe recipe, IFocusGroup focuses) {
        slot(builder, RecipeIngredientRole.INPUT, LEGEND_X[0], 80).addItemStack(JeiItems.frame());
        slot(builder, RecipeIngredientRole.INPUT, LEGEND_X[1], 80).addItemStack(JeiItems.casing());
        slot(builder, RecipeIngredientRole.INPUT, LEGEND_X[2], 80).addItemStack(new ItemStack(Items.LAVA_BUCKET));
        slot(builder, RecipeIngredientRole.OUTPUT, LEGEND_X[3], 80).addItemStack(JeiItems.grinder());
    }

    @Override
    public void draw(GrinderStructureRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
        ItemStack frame = JeiItems.frame();
        ItemStack casing = JeiItems.casing();
        ItemStack grinder = JeiItems.grinder();
        ItemStack lava = new ItemStack(Items.LAVA_BUCKET);

        for (int layer = 0; layer < 3; layer++) {
            Component title = Component.translatable("jei.repalamod.layer." + LAYER_KEYS[layer]);
            PaladiumGui.centeredLabel(g, title, LAYER_X[layer] + 27, 5, PaladiumGui.WHITE);
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 3; col++) {
                    int x = LAYER_X[layer] + col * 18;
                    int y = 14 + row * 18;
                    PaladiumGui.slot(g, x, y);
                    g.renderFakeItem(cell(layer, row, col, frame, casing, grinder, lava), x + 1, y + 1);
                }
            }
        }
        for (int i = 0; i < 4; i++) {
            Component text = Component.translatable("jei.repalamod.legend." + LEGEND_KEYS[i]);
            PaladiumGui.centeredLabel(g, text, LEGEND_X[i] + 8, 102, PaladiumGui.MUTED);
        }
    }

    private static ItemStack cell(int layer, int row, int col, ItemStack frame, ItemStack casing,
                                  ItemStack grinder, ItemStack lava) {
        if (layer != 1) return row == 1 && col == 1 ? casing : frame;
        if (row == 1 && col == 1) return lava;
        if (row == 2 && col == 1) return grinder;
        return row != 1 && col != 1 ? frame : casing;
    }
}
