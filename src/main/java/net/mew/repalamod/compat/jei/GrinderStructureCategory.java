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
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class GrinderStructureCategory implements IRecipeCategory<GrinderStructureRecipe> {
    public static final RecipeType<GrinderStructureRecipe> TYPE =
            RecipeType.create("repalamod", "grinder_structure", GrinderStructureRecipe.class);

    private static final int[] LAYER_X = {4, 68, 132};
    private static final String[] LAYER_KEYS = {"bottom", "middle", "top"};
    private static final int[] LEGEND_X = {4, 52, 100, 148};
    private static final String[] LEGEND_KEYS = {"frame", "casing", "lava", "grinder"};

    private final IDrawable background;
    private final IDrawable icon;

    public GrinderStructureCategory(IGuiHelper gui) {
        this.background = gui.createBlankDrawable(190, 112);
        this.icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, JeiItems.grinder());
    }

    @Override
    public RecipeType<GrinderStructureRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.repalamod.grinder.structure");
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
    public void setRecipe(IRecipeLayoutBuilder builder, GrinderStructureRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, LEGEND_X[0], 80).addItemStack(JeiItems.frame());
        builder.addSlot(RecipeIngredientRole.INPUT, LEGEND_X[1], 80).addItemStack(JeiItems.casing());
        builder.addSlot(RecipeIngredientRole.INPUT, LEGEND_X[2], 80).addItemStack(new ItemStack(Items.LAVA_BUCKET));
        builder.addSlot(RecipeIngredientRole.OUTPUT, LEGEND_X[3], 80).addItemStack(JeiItems.grinder());
    }

    @Override
    public void draw(GrinderStructureRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
        Font font = Minecraft.getInstance().font;
        ItemStack frame = JeiItems.frame();
        ItemStack casing = JeiItems.casing();
        ItemStack grinder = JeiItems.grinder();
        ItemStack lava = new ItemStack(Items.LAVA_BUCKET);

        for (int layer = 0; layer < 3; layer++) {
            Component title = Component.translatable("jei.repalamod.layer." + LAYER_KEYS[layer]);
            g.drawString(font, title, LAYER_X[layer] + 27 - font.width(title) / 2, 3, 0xFF555555, false);
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 3; col++) {
                    int x = LAYER_X[layer] + col * 18;
                    int y = 14 + row * 18;
                    g.fill(x, y, x + 18, y + 18, 0xFF373737);
                    g.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
                    g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
                    g.renderFakeItem(cell(layer, row, col, frame, casing, grinder, lava), x + 1, y + 1);
                }
            }
        }
        for (int i = 0; i < 4; i++) {
            Component text = Component.translatable("jei.repalamod.legend." + LEGEND_KEYS[i]);
            g.drawString(font, text, LEGEND_X[i] + 9 - font.width(text) / 2, 101, 0xFF555555, false);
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