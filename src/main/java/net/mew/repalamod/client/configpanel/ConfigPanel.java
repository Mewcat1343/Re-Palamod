package net.mew.repalamod.client.configpanel;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.profile.Preset;
import net.mew.repalamod.profile.Profile;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Settings of the world about to be created, over the whole screen: the presets, then switches in simple mode or
 * multipliers in advanced mode. Everything is placed from the size of the screen at each frame.
 */
public final class ConfigPanel {
    private static final ResourceLocation BUTTON = PaladiumGui.texture("config_panel_button");
    private static final int MARGIN = 20, GAP = 5, ROW = 22, ROW_H = 19, CHIP_H = 17, HINT_H = 24, WIDE = 560;
    private static final int LIT = 0xFF2B2A32, SWITCH_OFF = 0xFF55555F;

    private record Box(int x, int y, int w, int h) {
        boolean has(double mouseX, double mouseY) {
            return PaladiumGui.inside(mouseX, mouseY, x, y, w, h);
        }
    }

    /** One setting of the list: a switch or a multiplier. */
    private record Entry(@Nullable Toggle toggle, @Nullable Rate rate) {
        String key() {
            return toggle != null ? "toggle.repalamod." + toggle.id() : "rate.repalamod." + rate.id();
        }

        Enum<?> group() {
            return toggle != null ? toggle.group : rate.group;
        }
    }

    private final Profile.Draft draft;
    private final PanelTransition transition = new PanelTransition();
    private final Font font = Minecraft.getInstance().font;
    private int screenW, screenH;
    private boolean advanced;
    /** 0 shows everything, then come the groups of the switches or of the multipliers. */
    private int filter;
    private int scroll;
    @Nullable
    private Rate dragged;
    private boolean draggingBar;

    public ConfigPanel(Profile.Draft draft) {
        this.draft = draft;
    }

    public void layout(int w, int h) {
        screenW = w;
        screenH = h;
        scroll = Math.min(scroll, hiddenRows());
    }

    // --- Places ------------------------------------------------------------------------------------------------------

    private int right() {
        return screenW - PanelTransition.BUTTON_W - 12;
    }

    private int columns() {
        return screenW >= WIDE ? 3 : 2;
    }

    private Box chip(int index) {
        int perRow = screenW >= WIDE ? 6 : 3, width = (right() - MARGIN - (perRow - 1) * GAP) / perRow;
        return new Box(MARGIN + index % perRow * (width + GAP), 36 + index / perRow * (CHIP_H + 3), width, CHIP_H);
    }

    private Box tab(int index) {
        int width = screenW >= WIDE ? 74 : 56;
        return new Box(MARGIN + index * (width + GAP), chip(Preset.values().length - 1).y + CHIP_H + 8, width, CHIP_H);
    }

    private Enum<?>[] groups() {
        return advanced ? Rate.Group.values() : Toggle.Group.values();
    }

    /** At the right of the two modes. */
    private Box filter(int index) {
        int count = groups().length + 1, left = tab(1).x + tab(1).w + 10, width = Math.min(74, (right() - left - (count - 1) * 3) / count);
        return new Box(left + index * (width + 3), tab(0).y, width, CHIP_H);
    }

    private int listY() {
        return tab(0).y + CHIP_H + 6;
    }

    private int visibleRows() {
        return Math.max(1, (screenH - HINT_H - 6 - listY()) / ROW);
    }

    private List<Entry> entries() {
        List<Entry> entries = new ArrayList<>();
        if (advanced) for (Rate rate : Rate.values()) entries.add(new Entry(null, rate));
        else for (Toggle toggle : Toggle.values()) entries.add(new Entry(toggle, null));
        if (filter > 0) entries.removeIf(entry -> entry.group() != groups()[filter - 1]);
        return entries;
    }

    private int hiddenRows() {
        return Math.max(0, Mth.positiveCeilDiv(entries().size(), columns()) - visibleRows());
    }

    @Nullable
    private Box row(int index) {
        int row = index / columns() - scroll;
        if (index < 0 || row < 0 || row >= visibleRows()) return null;
        int width = (right() - 8 - MARGIN - (columns() - 1) * GAP) / columns();
        return new Box(MARGIN + index % columns() * (width + GAP), listY() + row * ROW, width, ROW_H);
    }

    private Box bar() {
        return new Box(right() - 4, listY(), 4, visibleRows() * ROW - 3);
    }

    private Box button() {
        return new Box(transition.buttonX(screenW), transition.buttonY(screenH), PanelTransition.BUTTON_W, PanelTransition.BUTTON_H);
    }

    // --- Drawing -----------------------------------------------------------------------------------------------------

    public void render(GuiGraphics g, int mouseX, int mouseY) {
        transition.advance(Util.getMillis());
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        int edge = transition.edge(screenW);
        if (edge > 0) {
            g.enableScissor(0, 0, Math.min(edge, screenW), screenH);
            renderContent(g, mouseX, mouseY);
            g.disableScissor();
            for (int i = 0; i < PanelTransition.SHADOW && !transition.isOpen(); i += 2) {
                int alpha = 0xC0 * (PanelTransition.SHADOW - i) / PanelTransition.SHADOW;
                g.fill(edge + i, 0, edge + i + 2, screenH, alpha << 24);
            }
        }
        renderButton(g, mouseX, mouseY);
        g.pose().popPose();
    }

    private void renderButton(GuiGraphics g, int mouseX, int mouseY) {
        Box box = button();
        boolean hovered = box.has(mouseX, mouseY), docked = transition.isClosed() || transition.isOpen();
        int right = docked ? box.w : box.w - 2; // glued to the edge of the screen, whole while it travels
        g.fill(box.x + 2, box.y, box.x + right, box.y + box.h, PaladiumGui.BACKGROUND);
        g.fill(box.x, box.y + 2, box.x + box.w, box.y + box.h - 2, PaladiumGui.BACKGROUND);
        int line = hovered ? PaladiumGui.SLOT_EDGE : PaladiumGui.EDGE;
        g.fill(box.x + 3, box.y + 2, box.x + right, box.y + 4, line);
        g.fill(box.x + 3, box.y + box.h - 4, box.x + right, box.y + box.h - 2, line);
        g.fill(box.x + 2, box.y + 4, box.x + 4, box.y + box.h - 4, line);
        if (!docked) g.fill(box.x + box.w - 4, box.y + 4, box.x + box.w - 2, box.y + box.h - 4, line);
        g.blit(BUTTON, box.x + 7, box.y + 9, 12, 12, 5, 7, 6, 6, 13, 31);
        boolean opened = transition.wantsOpen();
        g.blit(BUTTON, box.x + (opened && docked ? 4 : 5), box.y + 28, 16, 14, opened ? 12 : 4, 16, opened ? -8 : 8, 7, 13, 31);
    }

    private void renderContent(GuiGraphics g, int mouseX, int mouseY) {
        g.fill(0, 0, screenW, screenH, PaladiumGui.BACKGROUND);
        PaladiumGui.frame(g, 0, 0, screenW, screenH);
        PaladiumGui.title(g, Component.translatable("screen.repalamod.config_panel"), MARGIN + 1, 14, screenW / 2);
        boolean custom = draft.preset().equals(Profile.Draft.CUSTOM);
        if (custom) {
            Component text = Component.translatable("preset.repalamod.custom");
            PaladiumGui.label(g, text, right() - PaladiumGui.labelWidth(text), 20, PaladiumGui.ORANGE);
        }
        Component hint = Component.translatable(custom ? "screen.repalamod.hint.custom" : "screen.repalamod.hint");
        for (Preset preset : Preset.values()) {
            Box box = chip(preset.ordinal());
            chip(g, box, Component.translatable("preset.repalamod." + preset.id()), draft.preset().equals(preset.id()), box.has(mouseX, mouseY));
            if (box.has(mouseX, mouseY)) hint = Component.translatable("preset.repalamod." + preset.id() + ".info");
        }
        for (int i = 0; i < 2; i++) {
            Box box = tab(i);
            chip(g, box, Component.translatable(i == 0 ? "screen.repalamod.mode.simple" : "screen.repalamod.mode.advanced"), advanced == (i == 1), box.has(mouseX, mouseY));
            if (box.has(mouseX, mouseY)) hint = Component.translatable(i == 0 ? "screen.repalamod.mode.simple.info" : "screen.repalamod.mode.advanced.info");
        }
        for (int i = 0; i <= groups().length; i++) {
            Box box = filter(i);
            chip(g, box, Component.translatable("group.repalamod." + (i == 0 ? "all" : groups()[i - 1].name().toLowerCase(Locale.ROOT))), filter == i, box.has(mouseX, mouseY));
        }
        List<Entry> entries = entries();
        for (int i = 0; i < entries.size(); i++) {
            Box box = row(i);
            if (box == null) continue;
            boolean hovered = dragged == null ? box.has(mouseX, mouseY) : dragged == entries.get(i).rate;
            if (entries.get(i).toggle != null) renderSwitch(g, box, entries.get(i), hovered);
            else renderSlider(g, box, entries.get(i), hovered);
            if (hovered) hint = Component.translatable(entries.get(i).key() + ".info");
        }
        renderBar(g);
        int y = screenH - HINT_H;
        g.fill(MARGIN, y - 3, right(), y - 2, PaladiumGui.EDGE);
        g.drawString(font, fit(hint, right() - MARGIN), MARGIN, y + 2, PaladiumGui.MUTED, false);
    }

    private void chip(GuiGraphics g, Box box, Component text, boolean chosen, boolean hovered) {
        g.fill(box.x, box.y, box.x + box.w, box.y + box.h, hovered || chosen ? LIT : PaladiumGui.SLOT);
        PaladiumGui.outline(g, box.x, box.y, box.w, box.h, chosen ? PaladiumGui.RED : hovered ? PaladiumGui.SLOT_EDGE : PaladiumGui.EDGE);
        String fitted = fit(text, box.w - 4);
        g.drawString(font, fitted, box.x + (box.w - font.width(fitted)) / 2, box.y + (box.h - 8) / 2, chosen || hovered ? PaladiumGui.WHITE : PaladiumGui.SLOT_EDGE, false);
    }

    private void renderSwitch(GuiGraphics g, Box box, Entry entry, boolean hovered) {
        boolean on = draft.is(entry.toggle);
        row(g, box, entry, hovered, box.w - 38, on ? PaladiumGui.WHITE : PaladiumGui.MUTED);
        int x = box.x + box.w - 28, y = box.y + 5;
        g.fill(x, y, x + 22, y + 9, on ? 0xFF1F7A35 : PaladiumGui.BACKGROUND);
        PaladiumGui.outline(g, x, y, 22, 9, on ? PaladiumGui.GREEN : SWITCH_OFF);
        int knob = on ? x + 13 : x + 2;
        g.fill(knob, y + 2, knob + 7, y + 7, on ? PaladiumGui.WHITE : SWITCH_OFF);
    }

    private void renderSlider(GuiGraphics g, Box box, Entry entry, boolean hovered) {
        double value = draft.get(entry.rate);
        String text = String.format(Locale.ROOT, "x%.2f", value);
        row(g, box, entry, hovered, box.w - font.width(text) - 18, value > 0 ? PaladiumGui.WHITE : PaladiumGui.MUTED);
        g.drawString(font, text, box.x + box.w - 6 - font.width(text), box.y + 4, value == 1 ? PaladiumGui.SLOT_EDGE : PaladiumGui.ORANGE, false);
        int left = box.x + 6, width = box.w - 12, y = box.y + box.h - 5, filled = (int) Math.round(width * value / entry.rate.max);
        g.fill(left, y, left + width, y + 2, PaladiumGui.EDGE);
        g.fill(left, y, left + filled, y + 2, PaladiumGui.RED);
        int normal = left + (int) Math.round(width / entry.rate.max);
        g.fill(normal, y - 1, normal + 1, y + 3, PaladiumGui.SLOT_EDGE); // where x1 stands
        g.fill(left + filled - 1, y - 2, left + filled + 2, y + 4, PaladiumGui.WHITE);
    }

    private void row(GuiGraphics g, Box box, Entry entry, boolean hovered, int textWidth, int color) {
        g.fill(box.x, box.y, box.x + box.w, box.y + box.h, hovered ? LIT : PaladiumGui.SLOT);
        PaladiumGui.outline(g, box.x, box.y, box.w, box.h, hovered ? PaladiumGui.SLOT_EDGE : PaladiumGui.EDGE);
        g.drawString(font, fit(Component.translatable(entry.key()), textWidth), box.x + 6, box.y + (entry.rate == null ? 6 : 4), color, false);
    }

    private void renderBar(GuiGraphics g) {
        int hidden = hiddenRows();
        if (hidden == 0) return;
        Box bar = bar();
        int thumb = Math.max(12, bar.h * visibleRows() / (visibleRows() + hidden)), y = bar.y + (bar.h - thumb) * scroll / hidden;
        g.fill(bar.x, bar.y, bar.x + bar.w, bar.y + bar.h, PaladiumGui.SLOT);
        g.fill(bar.x, y, bar.x + bar.w, y + thumb, draggingBar ? PaladiumGui.WHITE : PaladiumGui.MUTED);
    }

    /** Shortened with dots rather than cut in the middle of a letter. */
    private String fit(Component text, int width) {
        if (font.width(text) <= width) return text.getString();
        FormattedText cut = font.substrByWidth(text, width - font.width("..."));
        return cut.getString() + "...";
    }

    // --- Mouse and keyboard ------------------------------------------------------------------------------------------

    /** Covers the screen under it from the moment it starts to open. */
    public boolean covers() {
        return !transition.isClosed();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button().has(mouseX, mouseY)) {
            transition.toggle();
            click();
            return true;
        }
        if (transition.isOpen() && button == 0) press(mouseX, mouseY);
        return covers();
    }

    private void press(double mouseX, double mouseY) {
        for (Preset preset : Preset.values()) {
            if (chip(preset.ordinal()).has(mouseX, mouseY)) {
                draft.load(preset);
                click();
            }
        }
        for (int i = 0; i < 2; i++) {
            if (!tab(i).has(mouseX, mouseY) || advanced == (i == 1)) continue;
            advanced = i == 1;
            filter = 0;
            scroll = 0;
            click();
            return;
        }
        for (int i = 0; i <= groups().length; i++) {
            if (!filter(i).has(mouseX, mouseY) || filter == i) continue;
            filter = i;
            scroll = 0;
            click();
            return;
        }
        if (hiddenRows() > 0 && bar().has(mouseX, mouseY)) {
            draggingBar = true;
            dragBar(mouseY);
        }
        List<Entry> entries = entries();
        for (int i = 0; i < entries.size(); i++) {
            Box box = row(i);
            if (box == null || !box.has(mouseX, mouseY)) continue;
            Entry entry = entries.get(i);
            if (entry.toggle != null) {
                draft.edit(entry.toggle, !draft.is(entry.toggle));
                click();
            } else {
                dragged = entry.rate;
                dragRate(mouseX);
            }
        }
    }

    public boolean mouseReleased() {
        dragged = null;
        draggingBar = false;
        return covers();
    }

    public boolean mouseDragged(double mouseX, double mouseY) {
        if (dragged != null) dragRate(mouseX);
        if (draggingBar) dragBar(mouseY);
        return covers();
    }

    /** By steps of 0.05, and an easy stop on x1. */
    private void dragRate(double mouseX) {
        Box box = row(entries().indexOf(new Entry(null, dragged)));
        if (box == null) return;
        double value = Mth.clamp((mouseX - box.x - 6) / (box.w - 12), 0.0D, 1.0D) * dragged.max;
        value = Math.abs(value - 1) < dragged.max * 0.015D ? 1 : Math.round(value * 20) / 20.0D;
        if (value != draft.get(dragged)) draft.edit(dragged, value);
    }

    private void dragBar(double mouseY) {
        Box bar = bar();
        scroll = Mth.clamp((int) Math.round((mouseY - bar.y) / bar.h * hiddenRows()), 0, hiddenRows());
    }

    public boolean scroll(double delta) {
        if (transition.isOpen()) scroll = Mth.clamp(scroll - (int) Math.signum(delta), 0, hiddenRows());
        return covers();
    }

    public boolean closeOnEscape() {
        if (!transition.wantsOpen()) return covers();
        transition.toggle();
        return true;
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}
