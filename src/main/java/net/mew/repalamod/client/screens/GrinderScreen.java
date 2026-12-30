package net.mew.repalamod.client.screens;

import net.mew.repalamod.grinder.GrinderBlockEntity;
import net.mew.repalamod.grinder.GrinderLayout;
import net.mew.repalamod.grinder.GrinderMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public class GrinderScreen extends AbstractContainerScreen<GrinderMenu> {
    private static final int BG = 0xFF1E1D23, PANEL = 0xFF161519, EDGE = 0xFF40404D, SLOT_EDGE = 0xFFB8B9C4;
    private static final int RED = 0xFFEF3926, DARK_RED = 0xFFBA1D0D, MUTED = 0xFF696A70, DIM = 0xFF3F3F4C;
    private static final int WHITE = 0xFFFFFFFF, ORANGE = 0xFFFF8A1F, GREEN = 0xFF37D45A, GRAY = 0xFF9AA0AA;

    public GrinderScreen(GrinderMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = GrinderLayout.W;
        this.imageHeight = GrinderLayout.H;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
        int gx = leftPos + GrinderLayout.GAUGE_X, gy = topPos + GrinderLayout.GAUGE_Y;
        if (mx >= gx && mx < gx + GrinderLayout.GAUGE_W && my >= gy && my < gy + GrinderLayout.GAUGE_H) {
            g.renderTooltip(font, Component.literal(menu.tank() + "/" + GrinderBlockEntity.MAX), mx, my);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {}

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + GrinderLayout.W, y + GrinderLayout.H, BG);
        outline(g, x + 3, y + 3, GrinderLayout.W - 6, GrinderLayout.H - 6, EDGE);

        g.pose().pushPose();
        g.pose().translate(x + 10, y + 8, 0);
        g.pose().scale(1.5F, 1.5F, 1F);
        g.drawString(font, "GRINDER", 1, 1, DARK_RED, false);
        g.drawString(font, "GRINDER", 0, 0, RED, false);
        g.pose().popPose();

        g.fill(x + GrinderLayout.CLOSE_X, y + GrinderLayout.CLOSE_Y,
                x + GrinderLayout.CLOSE_X + GrinderLayout.CLOSE_W, y + GrinderLayout.CLOSE_Y + GrinderLayout.CLOSE_H, RED);
        g.drawString(font, "x", x + GrinderLayout.CLOSE_X + 3, y + GrinderLayout.CLOSE_Y + 1, WHITE, false);

        section(g, x + 10, y + 26, "craft", GRAY, 108);
        section(g, x + 116, y + 26, "melt", RED, 216);
        section(g, x + 10, y + 84, "upgrade", ORANGE, 108);

        if (!menu.formed()) {
            g.drawString(font, Component.translatable("gui.repalamod.grinder.invalid_structure"), x + 84, y + 12, RED, false);
        }

        int color = menu.tankType() == 1 ? ORANGE : menu.tankType() == 2 ? GREEN : GRAY;

        slot(g, x + GrinderLayout.PATTERN_X, y + GrinderLayout.PATTERN_Y);
        slot(g, x + GrinderLayout.SOCKET_X, y + GrinderLayout.SOCKET_Y);
        slot(g, x + GrinderLayout.OUT_X, y + GrinderLayout.OUT_Y);
        arrow(g, x + GrinderLayout.CRAFT_ARROW_X, y + GrinderLayout.CRAFT_ARROW_Y,
                menu.craftProgress() / (float) menu.craftTotal(), color);

        slot(g, x + GrinderLayout.UP_TOOL_X, y + GrinderLayout.UP_Y);
        slot(g, x + GrinderLayout.UP_MOD_X, y + GrinderLayout.UP_Y);
        slot(g, x + GrinderLayout.UP_OUT_X, y + GrinderLayout.UP_Y);
        g.drawString(font, "+", x + GrinderLayout.UP_TOOL_X + 20, y + GrinderLayout.UP_Y + 5, MUTED, false);
        arrow(g, x + GrinderLayout.UP_ARROW_X, y + GrinderLayout.UP_Y,
                menu.upgradeProgress() / (float) GrinderBlockEntity.UPGRADE_TICKS, ORANGE);

        g.fill(x + GrinderLayout.PANEL_X, y + GrinderLayout.PANEL_Y,
                x + GrinderLayout.PANEL_X + GrinderLayout.PANEL_W, y + GrinderLayout.PANEL_Y + GrinderLayout.PANEL_H, PANEL);
        slot(g, x + GrinderLayout.MELT_X, y + GrinderLayout.MELT_Y);
        steam(g, x + GrinderLayout.MELT_X + 2, y + GrinderLayout.MELT_Y + 22, menu.meltProgress() > 0 ? color : DIM);
        gauge(g, x + GrinderLayout.GAUGE_X, y + GrinderLayout.GAUGE_Y, color);
        g.drawCenteredString(font, menu.tank() + "/" + GrinderBlockEntity.MAX,
                x + GrinderLayout.GAUGE_X + GrinderLayout.GAUGE_W / 2, y + GrinderLayout.GAUGE_Y + GrinderLayout.GAUGE_H + 5, MUTED);

        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) slot(g, x + GrinderLayout.INV_X + c * 18, y + GrinderLayout.INV_Y + r * 18);
        }
        for (int c = 0; c < 9; c++) slot(g, x + GrinderLayout.INV_X + c * 18, y + GrinderLayout.HOTBAR_Y);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (mx >= leftPos + GrinderLayout.CLOSE_X && mx < leftPos + GrinderLayout.CLOSE_X + GrinderLayout.CLOSE_W
                && my >= topPos + GrinderLayout.CLOSE_Y && my < topPos + GrinderLayout.CLOSE_Y + GrinderLayout.CLOSE_H) {
            onClose();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    private void section(GuiGraphics g, int x, int y, String key, int iconColor, int lineEnd) {
        Component text = Component.translatable("gui.repalamod.grinder." + key);
        g.fill(x, y, x + 8, y + 8, iconColor);
        g.drawString(font, text, x + 12, y, WHITE, false);
        int lineStart = x + 12 + font.width(text) + 4;
        if (lineStart < leftPos + lineEnd) g.fill(lineStart, y + 4, leftPos + lineEnd, y + 5, EDGE);
    }

    private static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    private static void slot(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, SLOT_EDGE);
        g.fill(x + 1, y + 1, x + 17, y + 17, PANEL);
    }

    private static void arrow(GuiGraphics g, int x, int y, float progress, int color) {
        int filled = (int) (24 * Mth.clamp(progress, 0F, 1F));
        for (int c = 0; c < 24; c++) {
            int half = c < 16 ? 2 : 8 - (c - 16);
            g.fill(x + c, y + 9 - half, x + c + 1, y + 9 + half, c < filled ? color : DIM);
        }
    }

    private static void steam(GuiGraphics g, int x, int y, int color) {
        for (int i = 0; i < 3; i++) g.fill(x + i * 5, y + (i % 2) * 3, x + i * 5 + 2, y + 12, color);
    }

    private void gauge(GuiGraphics g, int x, int y, int color) {
        outline(g, x, y, GrinderLayout.GAUGE_W, GrinderLayout.GAUGE_H, WHITE);
        int inner = GrinderLayout.GAUGE_H - 2;
        int height = (int) (inner * Mth.clamp(menu.tank() / (float) GrinderBlockEntity.MAX, 0F, 1F));
        g.fill(x + 1, y + 1 + inner - height, x + GrinderLayout.GAUGE_W - 1, y + 1 + inner, color);
        for (int i = 0; i < 7; i++) {
            int ty = y + 1 + (int) (inner * i / 6F);
            g.fill(x - (i % 2 == 0 ? 5 : 3), ty, x, ty + 1, WHITE);
        }
    }
}