package net.mew.repalamod.client.golem;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.golem.Golems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** What the stone windows of the golem share. */
final class GolemArt {
    static final int GOLD = 0xFFFFD322, PALE = 0xFFFFE3B0, INK = 0xFF4A2A14;

    private GolemArt() {}

    /** The title carved in the stone at the top. */
    static void title(GuiGraphics g, Component text, int centerX, int y, int most) {
        PaladiumGui.centeredTitle(g, text, centerX, y, most, PaladiumGui.WHITE, 0xFF37332B);
    }

    /** Readable on the gold as on the stone. */
    static void shaded(GuiGraphics g, Component text, float centerX, float y, int most, int color) {
        float w = Math.min(most, PaladiumGui.labelWidth(text));
        PaladiumWidgets.fitted(g, text, centerX - w / 2 + 1, y + 1, most, 0xFF1E1408);
        PaladiumWidgets.fitted(g, text, centerX - w / 2, y, most, color);
    }

    static void sprite(GuiGraphics g, String name, int x, int y, int w, int h) {
        PaladiumGui.sprite(g, "golem/" + name, x, y, w, h);
    }

    /** A picture that has another one for the mouse. */
    static boolean button(GuiGraphics g, String name, int x, int y, int w, int h, int mouseX, int mouseY) {
        boolean over = PaladiumGui.inside(mouseX, mouseY, x, y, w, h);
        sprite(g, name + (over ? "_hover" : ""), x, y, w, h);
        return over;
    }

    /** Only what is left of {@code part} of the picture, from the left or from the bottom. */
    static void part(GuiGraphics g, String name, int x, int y, int w, int h, float part, boolean up) {
        int long_ = Math.round((up ? h : w) * Math.max(0, Math.min(1, part)));
        if (long_ <= 0) return;
        g.blit(PaladiumGui.texture("golem/" + name), x, up ? y + h - long_ : y, up ? w : long_, up ? long_ : h, 0, up ? h - long_ : 0, up ? w : long_, up ? long_ : h, w, h);
    }

    static void ask(Golems.Action action, int golem, int what, int answer) {
        RepalamodMod.PACKET_HANDLER.sendToServer(new Golems.Ask(action, golem, what, answer, ""));
    }
}
