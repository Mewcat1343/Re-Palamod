package net.mew.repalamod.client.golem;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumScreen;
import net.mew.repalamod.content.golem.FoodMachineEntity;
import net.mew.repalamod.content.golem.FoodMachineMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/** Lava, a fibre, a mineral, a protein, and the book that says which ones. */
public class FoodMachineScreen extends PaladiumScreen<FoodMachineMenu> {
    private static final int BOOK_X = 243, BOOK_Y = 122, BOOK_W = 31, BOOK_H = 25;

    public FoodMachineScreen(FoodMachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, FoodMachineMenu.WIDTH, FoodMachineMenu.HEIGHT);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        GolemArt.sprite(g, "food", x, y, imageWidth, imageHeight);
        GolemArt.title(g, title, x + 178, y + 21, 180);
        PaladiumGui.closeButton(g, closeX(), closeY(), overClose(mouseX, mouseY));
        renderMachine(g, x, y, mouseX, mouseY);
    }

    @Override
    protected void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        GolemArt.part(g, "food/lava_full", x + 87, y + 93, 28, 124, menu.lava(), true);
        GolemArt.sprite(g, "food/lava_foreground", x + 80, y + 86, 43, 137);
        GolemArt.sprite(g, "food/fire_empty", x + 184, y + 113, 32, 39);
        GolemArt.part(g, "food/fire_full", x + 184, y + 113, 32, 39, menu.fire(), true);
        GolemArt.button(g, "food/book", x + BOOK_X, y + BOOK_Y, BOOK_W, BOOK_H, mouseX, mouseY);
    }

    @Override
    protected void renderHover(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        if (PaladiumGui.inside(mouseX, mouseY, x + BOOK_X, y + BOOK_Y, BOOK_W, BOOK_H)) g.renderTooltip(font, Component.translatable("golem.repalamod.book"), mouseX, mouseY);
        if (PaladiumGui.inside(mouseX, mouseY, x + 87, y + 93, 28, 124)) g.renderTooltip(font, Component.translatable("golem.repalamod.food.lava", Math.round(menu.lava() * 100)), mouseX, mouseY);
        for (int slot = FoodMachineEntity.LAVA; slot <= FoodMachineEntity.PROTEIN; slot++) {
            if (!menu.slots.get(slot).hasItem() && menu.getCarried().isEmpty() && PaladiumGui.inside(mouseX, mouseY, x + menu.slots.get(slot).x, y + menu.slots.get(slot).y, 16, 16)) g.renderTooltip(font, Component.translatable("golem.repalamod.food." + slot), mouseX, mouseY);
        }
    }

    @Override
    protected int closeX() {
        return leftPos + 292;
    }

    @Override
    protected int closeY() {
        return topPos + 14;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && PaladiumGui.inside(mouseX, mouseY, leftPos + BOOK_X, topPos + BOOK_Y, BOOK_W, BOOK_H)) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
            minecraft.player.closeContainer();
            minecraft.setScreen(new FoodBookScreen());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
