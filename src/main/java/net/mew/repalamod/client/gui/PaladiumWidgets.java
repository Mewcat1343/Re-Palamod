package net.mew.repalamod.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Buttons, bars and rows, in the colours of the interface textures of Paladium. */
public final class PaladiumWidgets {
    /** Light edge, body, sides and shadow of a button. */
    public enum Look {
        RED(0xFFFF847B, 0xFFEF3926, 0xFFDD2B1D, 0xFF92130C), GREEN(0xFF7FFF7B, 0xFF25E251, 0xFF57BE13, 0xFF34920C),
        GOLD(0xFFFFECA2, 0xFFFFD322, 0xFFFFC122, 0xFFFF9922), GRAY(0xFFD9D9D9, 0xFFA7A7A7, 0xFFB4B4B4, 0xFF5B5B5B);

        private final int light, body, side, shadow;

        Look(int light, int body, int side, int shadow) {
            this.light = light;
            this.body = body;
            this.side = side;
            this.shadow = shadow;
        }
    }

    private PaladiumWidgets() {}

    public static void button(GuiGraphics g, Component text, int x, int y, int w, int h, int mouseX, int mouseY, boolean active) {
        button(g, text, x, y, w, h, mouseX, mouseY, active, Look.RED);
    }

    /** Cut corners, a light edge above and a shadow below; the whole edge lights up under the mouse. */
    public static void button(GuiGraphics g, Component text, int x, int y, int w, int h, int mouseX, int mouseY, boolean active, Look look) {
        boolean over = active && PaladiumGui.inside(mouseX, mouseY, x, y, w, h);
        plate(g, x, y, w, h, active ? look : Look.GRAY, over, !active);
        float scale = Math.min(1.0F, (w - 6) / (float) Math.max(1, PaladiumGui.labelWidth(text)));
        g.pose().pushPose();
        g.pose().translate(x + w / 2.0F, y + h / 2.0F, 0);
        g.pose().scale(scale, scale, 1);
        PaladiumGui.centeredLabel(g, text, 0, -2.75F, active ? PaladiumGui.WHITE : PaladiumGui.MUTED);
        g.pose().popPose();
    }

    public static void plate(GuiGraphics g, int x, int y, int w, int h, Look look, boolean over, boolean dark) {
        int light = dark ? 0xFF55555F : look.light, side = dark ? 0xFF3A3A44 : over ? look.light : look.side, shadow = dark ? 0xFF26262C : over ? look.light : look.shadow;
        g.fill(x + 1, y, x + w - 1, y + 1, light);
        g.fill(x, y + 1, x + 1, y + h - 1, side);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, side);
        g.fill(x + 1, y + h - 1, x + w - 1, y + h, shadow);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, dark ? 0xFF323238 : look.body);
    }

    /** A square button with a picture: 0, or how much smaller than the button it is. */
    public static void iconButton(GuiGraphics g, String icon, int x, int y, int w, int h, int margin, int mouseX, int mouseY, boolean active) {
        plate(g, x, y, w, h, active ? Look.RED : Look.GRAY, active && PaladiumGui.inside(mouseX, mouseY, x, y, w, h), !active);
        PaladiumGui.sprite(g, icon, x + margin, y + margin, w - 2 * margin, h - 2 * margin);
    }

    /** A flat tab: red with a dark line under it when it is the open one. */
    public static void tab(GuiGraphics g, Component text, int x, int y, int w, int h, boolean chosen, int mouseX, int mouseY) {
        boolean over = !chosen && PaladiumGui.inside(mouseX, mouseY, x, y, w, h);
        g.fill(x, y, x + w, y + h, chosen ? PaladiumGui.RED : over ? 0xFF2C2B33 : PaladiumGui.PANEL);
        if (chosen) g.fill(x, y + h - 2, x + w, y + h, 0xFF92130C);
        float scale = Math.min(1.0F, (w - 4) / (float) Math.max(1, PaladiumGui.labelWidth(text)));
        g.pose().pushPose();
        g.pose().translate(x + w / 2.0F, y + h / 2.0F - (chosen ? 1 : 0), 0);
        g.pose().scale(scale, scale, 1);
        PaladiumGui.centeredLabel(g, text, 0, -2.75F, chosen ? PaladiumGui.WHITE : over ? PaladiumGui.WHITE : PaladiumGui.MUTED);
        g.pose().popPose();
    }

    /** A dark box with a thin coloured edge. */
    public static void box(GuiGraphics g, int x, int y, int w, int h, int edge) {
        g.fill(x, y, x + w, y + h, edge);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF16161A);
    }

    /** The money of the player, next to the banknote. */
    public static void money(GuiGraphics g, Component money, int x, int y, int w, int h) {
        box(g, x, y, w, h, 0xFF5AD401);
        PaladiumGui.sprite(g, "menu/dollar", x + 4, y + (h - 6) / 2, 11, 6);
        fitted(g, money, x + 19, y + (h - 5) / 2.0F, w - 23, PaladiumGui.WHITE);
    }

    /** A text of the game font, smaller: {@code scale} of its size. */
    public static void small(GuiGraphics g, Component text, float x, float y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(net.minecraft.client.Minecraft.getInstance().font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    /** Several lines of it. Returns the height they take. */
    public static float smallLines(GuiGraphics g, Component text, float x, float y, int w, float scale, int most, int color) {
        var font = net.minecraft.client.Minecraft.getInstance().font;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        int line = 0;
        for (var part : font.split(text, Math.round(w / scale))) {
            if (line == most) break;
            g.drawString(font, part, 0, 10 * line++, color, false);
        }
        g.pose().popPose();
        return 10 * line * scale;
    }

    /** A dark plate with cut corners, with a white edge under the mouse. */
    public static void row(GuiGraphics g, int x, int y, int w, int h, boolean over) {
        int edge = over ? PaladiumGui.WHITE : 0xFF323238;
        g.fill(x + 1, y, x + w - 1, y + h, edge);
        g.fill(x, y + 1, x + w, y + h - 1, edge);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF2A2A30);
    }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, float part) {
        g.fill(x, y, x + w, y + h, 0xFF26262C);
        g.fill(x, y, x + Math.round(w * Math.max(0, Math.min(1, part))), y + h, PaladiumGui.RED);
    }

    /** The thumb is as high as the part of the list that shows. */
    public static void scrollBar(GuiGraphics g, int x, int y, int h, int first, int shown, int all) {
        if (all <= shown) return;
        g.fill(x, y, x + 3, y + h, 0xFF413736);
        int thumb = Math.max(8, h * shown / all), top = (h - thumb) * first / (all - shown);
        g.fill(x, y + top, x + 3, y + top + thumb, 0xFF9E9E9E);
    }

    /** {@code text} on the left of {@code x}, made narrower when it does not fit. */
    public static void fitted(GuiGraphics g, Component text, float x, float y, int most, int color) {
        float scale = Math.min(1.0F, most / (float) Math.max(1, PaladiumGui.labelWidth(text)));
        g.pose().pushPose();
        g.pose().translate(x, y + 3 * (1 - scale), 0);
        g.pose().scale(scale, scale, 1);
        PaladiumGui.label(g, text, 0, 0, color);
        g.pose().popPose();
    }
}
