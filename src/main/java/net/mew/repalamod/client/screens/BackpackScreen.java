package net.mew.repalamod.client.screens;

import net.mew.repalamod.backpack.BackpackLayout;
import net.mew.repalamod.backpack.BackpackMenus;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class BackpackScreen extends AbstractContainerScreen<BackpackMenus> {
    private static final int NO_TINT = -1;

    private final BackpackLayout layout;
    private final int color;

    public BackpackScreen(BackpackMenus menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.layout = menu.layout();
        this.color = menu.color();
        this.imageWidth = layout.width;
        this.imageHeight = layout.height;
        this.titleLabelX = layout.storageX + 1;
        this.inventoryLabelX = layout.invX + 1;
        this.inventoryLabelY = layout.invLabelY;
    }

    @Override
    protected void init() {
        super.init();
        leftPos = Math.max(0, leftPos);
        topPos = Math.max(0, topPos);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos;
        int y = topPos;
        panel(g, x, y, imageWidth, imageHeight);
        for (int i = 0; i < layout.storage; i++) {
            slot(g, x + layout.storageSlotX(i) - 1, y + layout.storageSlotY(i) - 1, NO_TINT);
        }
        for (int i = 0; i < layout.ringCount; i++) {
            slot(g, x + layout.ringSlotX(i) - 1, y + layout.ringSlotY(i) - 1, color & 0xFFFFFF);
        }
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                slot(g, x + layout.invSlotX(c) - 1, y + layout.invSlotY(r) - 1, NO_TINT);
            }
        }
        for (int c = 0; c < 9; c++) {
            slot(g, x + layout.invSlotX(c) - 1, y + layout.hotbarY() - 1, NO_TINT);
        }
    }

    private static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFFFFFFF);
        g.fill(x + 3, y + 3, x + w - 1, y + h - 1, 0xFF555555);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xFFC6C6C6);
    }

    private static void slot(GuiGraphics g, int x, int y, int tint) {
        if (tint == NO_TINT) {
            g.fill(x, y, x + 18, y + 18, 0xFF373737);
            g.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
            g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
        } else {
            g.fill(x, y, x + 18, y + 18, 0xFF000000 | tint);
            g.fill(x + 1, y + 1, x + 17, y + 17, shade(tint, 0.45F));
        }
    }

    private static int shade(int rgb, float f) {
        int red = (int) (((rgb >> 16) & 255) * f);
        int green = (int) (((rgb >> 8) & 255) * f);
        int blue = (int) ((rgb & 255) * f);
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }
}
