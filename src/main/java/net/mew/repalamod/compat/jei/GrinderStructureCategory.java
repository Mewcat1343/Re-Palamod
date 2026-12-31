package net.mew.repalamod.compat.jei;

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
import net.mew.repalamod.registry.ModBlocks;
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
import net.minecraft.world.item.Items;

/** The machine turning in three dimensions, what it takes, and the eye that shows it in the world. */
final class GrinderStructureCategory extends PaladiumCategory<GrinderStructureRecipe> {
    static final RecipeType<GrinderStructureRecipe> TYPE = RecipeType.create("repalamod", "grinder_structure", GrinderStructureRecipe.class);
    private static final int VIEW_X = 4, VIEW_Y = 4, VIEW_W = 110, VIEW_H = 112, EYE_X = 122, EYE_Y = 92, EYE_W = 52, EYE_H = 20;
    private static final String[] PARTS = {"frame", "casing", "lava", "grinder"};
    /** Where the player has turned it by hand. */
    private static double yaw = 0, pitch = 25;

    GrinderStructureCategory(IGuiHelper gui) {
        super(gui, TYPE, Component.translatable("jei.repalamod.grinder.structure"), ModBlocks.GRINDER_BLOCK, 182, 120);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GrinderStructureRecipe recipe, IFocusGroup focuses) {
        slot(builder, RecipeIngredientRole.INPUT, 122, 7).addItemStack(JeiItems.frame().copyWithCount(20));
        slot(builder, RecipeIngredientRole.INPUT, 122, 27).addItemStack(JeiItems.casing().copyWithCount(5));
        slot(builder, RecipeIngredientRole.INPUT, 122, 47).addItemStack(new ItemStack(Items.LAVA_BUCKET));
        slot(builder, RecipeIngredientRole.OUTPUT, 122, 67).addItemStack(JeiItems.grinder());
    }

    @Override
    public void draw(GrinderStructureRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        // sunk like a slot
        g.fill(VIEW_X, VIEW_Y, VIEW_X + VIEW_W, VIEW_Y + VIEW_H, 0xFF373737);
        g.fill(VIEW_X + 1, VIEW_Y + 1, VIEW_X + VIEW_W, VIEW_Y + VIEW_H, 0xFFFFFFFF);
        g.fill(VIEW_X + 1, VIEW_Y + 1, VIEW_X + VIEW_W - 1, VIEW_Y + VIEW_H - 1, 0xFF8B8B8B);
        for (int i = 0; i < PARTS.length; i++) text(g, Component.translatable("jei.repalamod.legend." + PARTS[i]), 142, 11 + 20 * i, 39, i == 3 ? RED : GREY);
        boolean over = PaladiumGui.inside(mouseX, mouseY, EYE_X, EYE_Y, EYE_W, EYE_H);
        g.blitNineSliced(AbstractWidget.WIDGETS_LOCATION, EYE_X, EYE_Y, EYE_W, EYE_H, 20, 4, 200, 20, 0, over ? 86 : 66);
        g.blit(PaladiumGui.texture("eye"), EYE_X + EYE_W / 2 - 10, EYE_Y - 1, 0, 0, 21, 21, 21, 21);
        long now = Util.getMillis();
        GrinderModel.turning(g, VIEW_X + VIEW_W / 2.0F, VIEW_Y + VIEW_H / 2.0F, 21, (float) (now % 14_400 / 40.0D + yaw), (float) pitch, 0);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, GrinderStructureRecipe recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (!PaladiumGui.inside(mouseX, mouseY, EYE_X, EYE_Y, EYE_W, EYE_H)) return;
        tooltip.add(Component.translatable(GrinderBlueprint.active() ? "jei.repalamod.blueprint.hide" : "jei.repalamod.blueprint.show"));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, GrinderStructureRecipe recipe, IFocusGroup focuses) {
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
                GrinderBlueprint.toggle();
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
