package net.mew.repalamod.client.screens;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumScreen;
import net.mew.repalamod.content.grinder.GrinderBlockEntity;
import net.mew.repalamod.content.grinder.GrinderLayout;
import net.mew.repalamod.content.grinder.GrinderMenu;
import net.mew.repalamod.content.grinder.GrinderMetal;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public class GrinderScreen extends PaladiumScreen<GrinderMenu> {
    public GrinderScreen(GrinderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GrinderLayout.WIDTH, GrinderLayout.HEIGHT);
    }

    @Override
    protected void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        PaladiumGui.section(g, "section_craft", Component.translatable("gui.repalamod.grinder.craft"), x + GrinderLayout.SECTION_LEFT, y + GrinderLayout.CRAFT_TITLE_Y, x + GrinderLayout.SECTION_MIDDLE);
        PaladiumGui.section(g, "section_upgrade", Component.translatable("gui.repalamod.grinder.upgrade"), x + GrinderLayout.SECTION_LEFT, y + GrinderLayout.UPGRADE_TITLE_Y, x + GrinderLayout.SECTION_MIDDLE);
        PaladiumGui.section(g, "section_melt", Component.translatable("gui.repalamod.grinder.melt"), x + GrinderLayout.SECTION_RIGHT, y + GrinderLayout.CRAFT_TITLE_Y, x + GrinderLayout.SECTION_RIGHT + GrinderLayout.PANEL_W);

        PaladiumGui.progressRight(g, "arrow_right", x + GrinderLayout.ARROW_X, y + GrinderLayout.OUT_Y, GrinderLayout.ARROW_W, GrinderLayout.ARROW_H, menu.craftProgress() / (float) menu.craftTotal());
        PaladiumGui.progressRight(g, "arrow_right", x + GrinderLayout.ARROW_X, y + GrinderLayout.UPGRADE_Y, GrinderLayout.ARROW_W, GrinderLayout.ARROW_H, menu.upgradeProgress() / (float) GrinderBlockEntity.UPGRADE_TICKS);

        g.fill(x + GrinderLayout.SECTION_RIGHT, y + GrinderLayout.PANEL_Y, x + GrinderLayout.SECTION_RIGHT + GrinderLayout.PANEL_W, y + GrinderLayout.PANEL_Y + GrinderLayout.PANEL_H, PaladiumGui.PANEL);
        PaladiumGui.levelUp(g, "heat", x + GrinderLayout.MELT_X, y + GrinderLayout.MELT_Y + 21, 16, 16, menu.meltProgress() / (float) GrinderBlockEntity.MELT_TICKS, metal());
        gauge(g, x + GrinderLayout.GAUGE_X, y + GrinderLayout.GAUGE_Y);
        Component text = menu.formed() ? Component.literal(menu.tank() + "/" + GrinderBlockEntity.MAX) : Component.translatable("gui.repalamod.grinder.invalid_structure");
        PaladiumGui.centeredLabel(g, text, x + (menu.formed() ? GrinderLayout.GAUGE_X + GrinderLayout.GAUGE_W / 2.0F : GrinderLayout.SECTION_RIGHT + GrinderLayout.PANEL_W / 2.0F),
                y + GrinderLayout.GAUGE_Y + GrinderLayout.GAUGE_H + 6, menu.formed() ? PaladiumGui.MUTED : PaladiumGui.RED);
    }

    /** Colour of the metal in the tank. */
    private int metal() {
        GrinderMetal metal = GrinderMetal.byIndex(menu.tankType());
        return metal == null ? PaladiumGui.RED : metal.color();
    }

    private void gauge(GuiGraphics g, int x, int y) {
        int inner = GrinderLayout.GAUGE_H - 2;
        int height = Math.round(inner * Mth.clamp(menu.tank() / (float) GrinderBlockEntity.MAX, 0F, 1F));
        g.fill(x, y, x + GrinderLayout.GAUGE_W, y + GrinderLayout.GAUGE_H, PaladiumGui.BACKGROUND);
        g.fill(x + 1, y + 1 + inner - height, x + GrinderLayout.GAUGE_W - 1, y + 1 + inner, metal());
        if (height > 1) g.fill(x + 1, y + 1 + inner - height, x + GrinderLayout.GAUGE_W - 1, y + 2 + inner - height, 0x60FFFFFF);
        PaladiumGui.outline(g, x, y, GrinderLayout.GAUGE_W, GrinderLayout.GAUGE_H, PaladiumGui.WHITE);
        for (int mark = 1; mark < 8; mark++) {
            int length = mark == 4 ? 10 : mark % 2 == 0 ? 7 : 4, markY = y + GrinderLayout.GAUGE_H * mark / 8;
            g.fill(x + 1, markY, x + 1 + length, markY + 1, PaladiumGui.WHITE);
        }
    }

    @Override
    protected void renderHover(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        if (PaladiumGui.inside(mouseX, mouseY, x + GrinderLayout.GAUGE_X, y + GrinderLayout.GAUGE_Y, GrinderLayout.GAUGE_W, GrinderLayout.GAUGE_H)) {
            g.renderTooltip(font, Component.translatable("gui.repalamod.grinder.tank", menu.tank(), GrinderBlockEntity.MAX), mouseX, mouseY);
        }
    }
}
