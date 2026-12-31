package net.mew.repalamod.compat.jei;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import com.mojang.math.Axis;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/** A JEI page with the look of those of the game. */
abstract class PaladiumCategory<T> implements IRecipeCategory<T> {
    private final RecipeType<T> type;
    private final Component title;
    static final int GREY = 0xFF404040, RED = 0xFFA02010, GREEN = 0xFF1E7A2E;
    private static IDrawable slot;
    private final IDrawable background, arrow, icon;

    PaladiumCategory(IGuiHelper gui, RecipeType<T> type, Component title, Supplier<? extends ItemLike> machine, int width, int height) {
        this.type = type;
        this.title = title;
        this.background = gui.createBlankDrawable(width, height);
        this.arrow = gui.getRecipeArrow();
        slot = gui.getSlotDrawable();
        this.icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(machine.get()));
    }

    /** {@code x} and {@code y} are where the item is drawn; its case goes around. */
    static IRecipeSlotBuilder slot(IRecipeLayoutBuilder builder, RecipeIngredientRole role, int x, int y) {
        return builder.addSlot(role, x, y).setBackground(slot, -1, -1);
    }

    void arrowRight(GuiGraphics g, int x, int y) {
        arrow.draw(g, x, y);
    }

    void arrowDown(GuiGraphics g, int x, int y) {
        g.pose().pushPose();
        g.pose().translate(x + arrow.getHeight(), y, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(90));
        arrow.draw(g, 0, 0);
        g.pose().popPose();
    }

    /** With the font and the grey of the game, narrower when there is no room. */
    static void text(GuiGraphics g, Component text, int x, int y, int most, int color) {
        Font font = Minecraft.getInstance().font;
        float scale = Math.min(1.0F, most / (float) Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y + 4 * (1 - scale), 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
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
}
