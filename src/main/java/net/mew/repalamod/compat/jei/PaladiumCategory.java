package net.mew.repalamod.compat.jei;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/** A JEI page with the look of the machines: dark window, pale cases. */
abstract class PaladiumCategory<T> implements IRecipeCategory<T> {
    private final RecipeType<T> type;
    private final Component title;
    private final IDrawable background, icon;

    PaladiumCategory(IGuiHelper gui, RecipeType<T> type, Component title, Supplier<? extends ItemLike> machine, int width, int height) {
        this.type = type;
        this.title = title;
        this.background = new Painted(width, height, (g, x, y) -> g.fill(x, y, x + width, y + height, PaladiumGui.BACKGROUND));
        this.icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(machine.get()));
    }

    /** {@code x} and {@code y} are where the item is drawn; its case goes around. */
    static IRecipeSlotBuilder slot(IRecipeLayoutBuilder builder, RecipeIngredientRole role, int x, int y) {
        boolean output = role == RecipeIngredientRole.OUTPUT;
        return builder.addSlot(role, x, y).setBackground(new Painted(18, 18, (g, left, top) ->
                PaladiumGui.slot(g, left, top, output ? PaladiumGui.RED : PaladiumGui.SLOT_EDGE, PaladiumGui.SLOT)), -1, -1);
    }

    @Override
    public RecipeType<T> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    @SuppressWarnings("removal")
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    private interface Painter {
        void paint(GuiGraphics g, int x, int y);
    }

    private record Painted(int width, int height, Painter painter) implements IDrawable {
        @Override
        public int getWidth() {
            return width;
        }

        @Override
        public int getHeight() {
            return height;
        }

        @Override
        public void draw(GuiGraphics g, int x, int y) {
            painter.paint(g, x, y);
        }
    }
}
