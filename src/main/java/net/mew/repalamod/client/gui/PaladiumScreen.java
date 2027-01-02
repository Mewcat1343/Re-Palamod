package net.mew.repalamod.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

import org.jetbrains.annotations.Nullable;

/** Window of a machine: frame, title, red button, and one case under each slot of the menu, wherever the menu puts it. */
public abstract class PaladiumScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> implements InterfaceSize.Sized {
    protected PaladiumScreen(T menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title);
        imageWidth = width;
        imageHeight = height;
    }

    /** What stands between the frame and the slots, at the position of the window. */
    protected abstract void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY);

    /** Tooltips of the parts that are not slots. */
    protected void renderHover(GuiGraphics g, int x, int y, int mouseX, int mouseY) {}

    protected void renderSlot(GuiGraphics g, Slot slot, int x, int y) {
        PaladiumGui.slot(g, x, y);
    }

    /** Pale icon of what a slot expects, shown while it is empty. */
    @Nullable
    protected String hint(Slot slot) {
        return null;
    }

    @Override
    protected void init() {
        super.init();
        leftPos = Math.max(0, leftPos);
        topPos = Math.max(0, topPos);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        MenuEffects.background(this, g);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        renderHover(g, leftPos, topPos, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        PaladiumGui.frame(g, leftPos, topPos, imageWidth, imageHeight);
        PaladiumGui.title(g, title, leftPos + 21, topPos + 15, imageWidth - 60);
        PaladiumGui.closeButton(g, closeX(), closeY(), overClose(mouseX, mouseY));
        renderMachine(g, leftPos, topPos, mouseX, mouseY);
        for (Slot slot : menu.slots) {
            if (!slot.isActive()) continue;
            renderSlot(g, slot, leftPos + slot.x - 1, topPos + slot.y - 1);
            String hint = slot.hasItem() ? null : hint(slot);
            if (hint != null) PaladiumGui.sprite(g, hint, leftPos + slot.x, topPos + slot.y, 16, 16);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {}

    protected int closeX() {
        return leftPos + imageWidth - 27;
    }

    protected int closeY() {
        return topPos + 17;
    }

    protected boolean overClose(double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, closeX(), closeY(), PaladiumGui.CLOSE_SIZE, PaladiumGui.CLOSE_SIZE);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && overClose(mouseX, mouseY)) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public int windowWidth() {
        return imageWidth;
    }

    @Override
    public int windowHeight() {
        return imageHeight;
    }
}
