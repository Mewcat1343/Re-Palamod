package net.mew.repalamod.compat.jei;

import java.util.ArrayList;
import java.util.List;
import com.mojang.blaze3d.platform.InputConstants;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.inputs.IJeiInputHandler;
import mezz.jei.api.gui.inputs.IJeiUserInput;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.mew.repalamod.client.grinder.GrinderBlueprint;
import net.mew.repalamod.client.grinder.GrinderModel;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.block.Multiblock;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** The machine turning in three dimensions, what it takes, and the eye that shows it in the world. */
final class StructureCategory extends PaladiumCategory<Multiblock> {
    static final RecipeType<Multiblock> GRINDER = type("grinder_structure"), GUARDIAN_BOX = type("guardian_box_structure");
    private static final int VIEW_X = 4, VIEW_Y = 4, VIEW_W = 110, VIEW_H = 112, EYE_X = 122, EYE_Y = 92, EYE_W = 52, EYE_H = 20;
    /** Where the player has turned it by hand. */
    private static double yaw = 0, pitch = 25;

    StructureCategory(IGuiHelper gui, RecipeType<Multiblock> type, Multiblock shape) {
        super(gui, type, Component.translatable("jei.repalamod." + shape.id() + ".structure"), shape.machine(), 182, 120);
    }

    private static RecipeType<Multiblock> type(String id) {
        return RecipeType.create("repalamod", id, Multiblock.class);
    }

    /** What the machine is made of, its own block last. */
    private static List<ItemStack> parts(Multiblock shape) {
        List<ItemStack> parts = new ArrayList<>();
        boolean same = shape.edge().get() == shape.face().get();
        parts.add(new ItemStack(shape.edge().get(), same ? 25 : 20));
        if (!same) parts.add(new ItemStack(shape.face().get(), 5));
        parts.add(new ItemStack(shape.bucket().get()));
        parts.add(new ItemStack(shape.machine().get()));
        return parts;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Multiblock recipe, IFocusGroup focuses) {
        List<ItemStack> parts = parts(recipe);
        for (int i = 0; i < parts.size(); i++) slot(builder, i == parts.size() - 1 ? RecipeIngredientRole.OUTPUT : RecipeIngredientRole.INPUT, 122, 7 + 20 * i).addItemStack(parts.get(i));
    }

    @Override
    public void draw(Multiblock recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        // sunk like a slot
        g.fill(VIEW_X, VIEW_Y, VIEW_X + VIEW_W, VIEW_Y + VIEW_H, 0xFF373737);
        g.fill(VIEW_X + 1, VIEW_Y + 1, VIEW_X + VIEW_W, VIEW_Y + VIEW_H, 0xFFFFFFFF);
        g.fill(VIEW_X + 1, VIEW_Y + 1, VIEW_X + VIEW_W - 1, VIEW_Y + VIEW_H - 1, 0xFF8B8B8B);
        List<ItemStack> parts = parts(recipe);
        for (int i = 0; i < parts.size(); i++) text(g, legend(recipe, parts.size() - 1 - i), 142, 11 + 20 * i, 39, i == parts.size() - 1 ? RED : GREY);
        boolean over = PaladiumGui.inside(mouseX, mouseY, EYE_X, EYE_Y, EYE_W, EYE_H);
        g.blitNineSliced(AbstractWidget.WIDGETS_LOCATION, EYE_X, EYE_Y, EYE_W, EYE_H, 20, 4, 200, 20, 0, over ? 86 : 66);
        g.blit(PaladiumGui.texture("eye"), EYE_X + EYE_W / 2 - 10, EYE_Y - 1, 0, 0, 21, 21, 21, 21);
        long now = Util.getMillis();
        GrinderModel.turning(recipe, g, VIEW_X + VIEW_W / 2.0F, VIEW_Y + VIEW_H / 2.0F, 21, (float) (now % 14_400 / 40.0D + yaw), (float) pitch, 0);
    }

    /** @param last 0 for the machine, 1 for the liquid, then the blocks */
    private static Component legend(Multiblock shape, int last) {
        boolean same = shape.edge().get() == shape.face().get();
        return last == 1 ? shape.heart().get().getName() : Component.translatable("jei.repalamod.legend." + (last == 0 ? "machine" : last == 2 && !same ? "casing" : "frame"));
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, Multiblock recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (!PaladiumGui.inside(mouseX, mouseY, EYE_X, EYE_Y, EYE_W, EYE_H)) return;
        tooltip.add(Component.translatable(GrinderBlueprint.shows(recipe) ? "jei.repalamod.blueprint.hide" : "jei.repalamod.blueprint.show"));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, Multiblock recipe, IFocusGroup focuses) {
        builder.addInputHandler(new IJeiInputHandler() {
            @Override
            public ScreenRectangle getArea() {
                return new ScreenRectangle(EYE_X, EYE_Y, EYE_W, EYE_H);
            }

            @Override
            public boolean handleInput(double mouseX, double mouseY, IJeiUserInput input) {
                if (input.getKey().getType() != InputConstants.Type.MOUSE || input.getKey().getValue() != InputConstants.MOUSE_BUTTON_LEFT) return false;
                if (input.isSimulate()) return true;
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                GrinderBlueprint.toggle(recipe);
                return true;
            }
        });
        builder.addInputHandler(new IJeiInputHandler() {
            @Override
            public ScreenRectangle getArea() {
                return new ScreenRectangle(VIEW_X, VIEW_Y, VIEW_W, VIEW_H);
            }

            @Override
            public boolean handleMouseDragged(double mouseX, double mouseY, InputConstants.Key button, double dragX, double dragY) {
                yaw += dragX * 1.5D;
                pitch = Mth.clamp(pitch + dragY, -80, 80);
                return true;
            }
        });
    }
}
