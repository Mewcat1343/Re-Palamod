package net.mew.repalamod.client.screens;

import net.mew.repalamod.palafurnace.PalafurnaceLayout;
import net.mew.repalamod.palafurnace.PalafurnaceMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;

public class PalafurnaceScreen extends AbstractContainerScreen<PalafurnaceMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation("repalamod", "textures/gui/palafurnace.png");

    public PalafurnaceScreen(PalafurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = PalafurnaceLayout.GUI_W;
        this.imageHeight = PalafurnaceLayout.GUI_H;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);

        int arrowX = this.leftPos + PalafurnaceLayout.ARROW_X;
        int arrowY = this.topPos + PalafurnaceLayout.ARROW_Y;
        if (mouseX >= arrowX && mouseX < arrowX + PalafurnaceLayout.ARROW_W
                && mouseY >= arrowY && mouseY < arrowY + PalafurnaceLayout.ARROW_H) {
            graphics.renderTooltip(this.font,
                    Component.translatable("gui.repalamod.palafurnace.speed", String.format(Locale.ROOT, "%.2f", this.menu.speed())),
                    mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, this.imageWidth, this.imageHeight, 0.0F, 0.0F,
                PalafurnaceLayout.TEX_W, PalafurnaceLayout.TEX_H, PalafurnaceLayout.TEX_W, PalafurnaceLayout.TEX_H);

        int flameHeight = Math.round(this.menu.litFraction() * PalafurnaceLayout.FLAME_H);
        if (flameHeight > 0) {
            int fx = this.leftPos + PalafurnaceLayout.FLAME_X;
            int fy = this.topPos + PalafurnaceLayout.FLAME_Y + PalafurnaceLayout.FLAME_H;
            graphics.fill(fx, fy - flameHeight, fx + PalafurnaceLayout.FLAME_W, fy, 0xFFFF8A1E);
        }

        int limit = this.leftPos + PalafurnaceLayout.ARROW_X + Math.round(this.menu.progressFraction() * PalafurnaceLayout.ARROW_W);
        fillClipped(graphics, 133, 84, 150, 89, limit);
        fillClipped(graphics, 150, 77, 154, 96, limit);
        fillClipped(graphics, 154, 84, 162, 89, limit);
    }

    private void fillClipped(GuiGraphics graphics, int x0, int y0, int x1, int y1, int limit) {
        int left = this.leftPos + x0;
        int right = Math.min(this.leftPos + x1, limit);
        if (right > left) {
            graphics.fill(left, this.topPos + y0, right, this.topPos + y1, 0xFFE0E0E8);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int cx = this.leftPos + PalafurnaceLayout.CLOSE_X;
        int cy = this.topPos + PalafurnaceLayout.CLOSE_Y;
        if (button == 0 && mouseX >= cx && mouseX < cx + PalafurnaceLayout.CLOSE_W
                && mouseY >= cy && mouseY < cy + PalafurnaceLayout.CLOSE_H) {
            this.onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}