package net.mew.repalamod.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** A page made of items, arrows and short lines, for what is not a recipe of the game: a structure, a cauldron, an anvil. */
final class Card {
    private record Cell(RecipeIngredientRole role, int x, int y, boolean framed, List<ItemStack> stacks) {}

    private record Line(Component text, int x, int y, int most, int color) {}

    private final List<Cell> cells = new ArrayList<>();
    private final List<Line> lines = new ArrayList<>();
    private final List<int[]> arrows = new ArrayList<>();

    private Card cell(RecipeIngredientRole role, int x, int y, boolean framed, ItemStack... stacks) {
        cells.add(new Cell(role, x, y, framed, List.of(stacks)));
        return this;
    }

    Card in(int x, int y, ItemStack... stacks) {
        return cell(RecipeIngredientRole.INPUT, x, y, true, stacks);
    }

    Card in(int x, int y, ItemLike item) {
        return in(x, y, new ItemStack(item));
    }

    Card out(int x, int y, ItemStack... stacks) {
        return cell(RecipeIngredientRole.OUTPUT, x, y, true, stacks);
    }

    /** A block of a structure, without its case. */
    Card block(int x, int y, ItemLike item) {
        return cell(RecipeIngredientRole.INPUT, x, y, false, new ItemStack(item));
    }

    Card arrow(int x, int y) {
        arrows.add(new int[] {x, y});
        return this;
    }

    Card text(int x, int y, int most, int color, String key, Object... values) {
        lines.add(new Line(Component.translatable("jei.repalamod." + key, values), x, y, most, color));
        return this;
    }

    Card text(int x, int y, int most, Component text) {
        lines.add(new Line(text, x, y, most, PaladiumCategory.GREY));
        return this;
    }

    /** All the cards of one machine. */
    static final class Category extends PaladiumCategory<Card> {
        Category(IGuiHelper gui, RecipeType<Card> type, Supplier<? extends ItemLike> machine, int width, int height) {
            super(gui, type, Component.translatable("jei.repalamod." + type.getUid().getPath()), machine, width, height);
        }

        static RecipeType<Card> type(String id) {
            return RecipeType.create("repalamod", id, Card.class);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Card card, IFocusGroup focuses) {
            for (Cell cell : card.cells) (cell.framed ? slot(builder, cell.role, cell.x, cell.y) : builder.addSlot(cell.role, cell.x, cell.y)).addItemStacks(cell.stacks);
        }

        @Override
        public void draw(Card card, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            for (int[] arrow : card.arrows) arrowRight(g, arrow[0], arrow[1]);
            for (Line line : card.lines) PaladiumCategory.text(g, line.text, line.x, line.y, line.most, line.color);
        }
    }
}
