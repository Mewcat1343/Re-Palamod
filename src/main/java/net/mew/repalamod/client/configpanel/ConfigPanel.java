package net.mew.repalamod.client.configpanel;

import net.mew.repalamod.client.gui.InterfaceSize;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.profile.Choice;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * The settings over the whole screen, in one column at the left: the version of Paladium, then every switch, and the
 * multipliers when they are asked for. Each one says what it changes. In a running world, only the few settings that can
 * still change are there.
 */
public final class ConfigPanel {
    private static final ResourceLocation BUTTON = PaladiumGui.texture("config_panel_button");
    private static final int LEFT = 30, TOP = 26, BOTTOM = 18, COLUMN = 380, INDENT = 32, LINE = 10, SWITCH_W = 22, SLIDER_W = 150, STEP = 24, SHADOW = 40;
    private static final int LIT = 0xFF25242B, SWITCH_OFF = 0xFF55555F;

    private enum Kind { VERSION, SECTION, SWITCH, SLIDER, ADVANCED, CHOICE }

    /** One line of the list, {@code y} pixels under its top, with its explanation cut to the width of the column. */
    private record Entry(Kind kind, @Nullable Toggle toggle, @Nullable Rate rate, @Nullable Choice choice, Component name, List<FormattedCharSequence> info, int y, int height) {}

    private final Profile.Draft draft;
    /** Null before the world exists. In a running world, told of each change. */
    @Nullable
    private final Consumer<Toggle> live;
    private final PanelTransition transition = new PanelTransition();
    private final Font font = Minecraft.getInstance().font;
    private final List<Entry> entries = new ArrayList<>();
    private int screenW, screenH, length;
    private boolean advanced;
    private double scroll;
    @Nullable
    private Rate dragged;
    private boolean draggingBar;

    public ConfigPanel(Profile.Draft draft, @Nullable Consumer<Toggle> live) {
        this.draft = draft;
        this.live = live;
    }

    // --- Places ------------------------------------------------------------------------------------------------------

    public void layout(int w, int h) {
        screenW = w;
        screenH = h;
        entries.clear();
        length = 0;
        if (live == null) {
            add(Kind.VERSION, null, null, version(), Component.translatable("preset.repalamod." + draft.preset() + ".info"));
        }
        length += entries.isEmpty() ? 0 : 8;
        add(Kind.SECTION, null, null, Component.translatable("group.repalamod.interface"), null);
        choice(null);
        for (Toggle.Group group : Toggle.Group.values()) {
            List<Toggle> toggles = java.util.Arrays.stream(Toggle.values()).filter(toggle -> toggle.group == group && (live == null || toggle.isLive())).toList();
            if (toggles.isEmpty()) continue;
            section(group);
            if (group == Toggle.Group.PLAYERS && live == null) for (Choice choice : Choice.values()) choice(choice);
            for (Toggle toggle : toggles) add(Kind.SWITCH, toggle, null, Component.translatable("toggle.repalamod." + toggle.id()), Component.translatable("toggle.repalamod." + toggle.id() + ".info"));
        }
        if (live == null) {
            section(null);
            add(Kind.ADVANCED, null, null, Component.translatable("screen.repalamod.mode.advanced"), Component.translatable("screen.repalamod.mode.advanced.info"));
            if (advanced) for (Rate rate : Rate.values()) add(Kind.SLIDER, null, rate, Component.translatable("rate.repalamod." + rate.id()), Component.translatable("rate.repalamod." + rate.id() + ".info"));
        }
        scrollTo(scroll);
    }

    private Component version() {
        return Component.translatable("preset.repalamod." + draft.preset());
    }

    private void section(@Nullable Toggle.Group group) {
        length += entries.isEmpty() ? 0 : 8;
        add(Kind.SECTION, null, null, Component.translatable("group.repalamod." + (group == null ? "rates" : group.name().toLowerCase(Locale.ROOT))), null);
    }

    /** Null for the size of the interfaces, which belongs to the player. */
    private void choice(@Nullable Choice choice) {
        String key = "choice.repalamod." + (choice == null ? "interface" : choice.id());
        List<FormattedCharSequence> lines = font.split(answer(choice, ".info"), width() - INDENT);
        entries.add(new Entry(Kind.CHOICE, null, null, choice, Component.translatable(key), lines, length, 34 + lines.size() * LINE));
        length += 34 + lines.size() * LINE;
    }

    private Component answer(@Nullable Choice choice, String end) {
        return Component.translatable("choice.repalamod." + (choice == null ? "interface." + InterfaceSize.current().id() : choice.id() + "." + choice.values.get(draft.get(choice))) + end);
    }

    private void add(Kind kind, @Nullable Toggle toggle, @Nullable Rate rate, Component name, @Nullable Component info) {
        List<FormattedCharSequence> lines = info == null ? List.of() : font.split(info, width() - (kind == Kind.VERSION ? 0 : INDENT));
        int height = switch (kind) {
            case SECTION -> 16;
            case VERSION -> 38 + lines.size() * LINE;
            case SLIDER -> 25 + lines.size() * LINE;
            default -> 16 + lines.size() * LINE;
        };
        entries.add(new Entry(kind, toggle, rate, null, name, lines, length, height));
        length += height;
    }

    private int width() {
        return Math.min(COLUMN, screenW - PanelTransition.BUTTON_W - LEFT - 26);
    }

    /** Under the title and its line of text. */
    private int listTop() {
        return TOP + 38;
    }

    private int listHeight() {
        return screenH - BOTTOM - listTop();
    }

    private int hidden() {
        return Math.max(0, length - listHeight());
    }

    private void scrollTo(double value) {
        scroll = Mth.clamp(value, 0, hidden());
    }

    private int y(Entry entry) {
        return listTop() + entry.y - (int) Math.round(scroll);
    }

    private int barX() {
        return LEFT + width() + 10;
    }

    private static int arrowX(Entry entry, boolean next) {
        return LEFT + (entry.kind == Kind.CHOICE ? INDENT : 0) + (next ? 154 : 0);
    }

    /** The two arrows round the name of the version, or round an answer. */
    private boolean onArrow(Entry entry, boolean next, double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, arrowX(entry, next), y(entry) + 17 - (entry.kind == Kind.CHOICE ? 2 : 0), 16, 15);
    }

    @Nullable
    private Entry at(double mouseX, double mouseY) {
        if (mouseY < listTop() || mouseY >= listTop() + listHeight() || mouseX < LEFT - 6 || mouseX >= LEFT + width() + 4) return null;
        for (Entry entry : entries) if (mouseY >= y(entry) && mouseY < y(entry) + entry.height) return entry;
        return null;
    }

    private boolean onButton(double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, transition.buttonX(screenW), Math.round(transition.buttonY(screenH)), PanelTransition.BUTTON_W, PanelTransition.BUTTON_H);
    }

    // --- Drawing -----------------------------------------------------------------------------------------------------

    public void render(GuiGraphics g, int mouseX, int mouseY) {
        transition.advance(Util.getMillis());
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        float x = transition.panelX(screenW);
        if (x < screenW) {
            g.pose().pushPose();
            g.pose().translate(x, 0, 0);
            for (int i = 2; i <= SHADOW && x > 0; i += 2) g.fill(-i, 0, 2 - i, screenH, 0xA0 * (SHADOW - i) / SHADOW << 24);
            renderContent(g, mouseX, mouseY, Mth.ceil(x));
            g.pose().popPose();
        }
        renderButton(g, onButton(mouseX, mouseY));
        g.pose().popPose();
    }

    private void renderButton(GuiGraphics g, boolean hovered) {
        int x = transition.buttonX(screenW), y = 0, w = PanelTransition.BUTTON_W, h = PanelTransition.BUTTON_H;
        g.pose().pushPose();
        g.pose().translate(0, transition.buttonY(screenH), 0);
        g.fill(x + 2, y, x + w, y + h, PaladiumGui.BACKGROUND);
        g.fill(x, y + 2, x + w, y + h - 2, PaladiumGui.BACKGROUND);
        int line = hovered ? PaladiumGui.SLOT_EDGE : PaladiumGui.EDGE;
        g.fill(x + 3, y + 2, x + w, y + 4, line);
        g.fill(x + 3, y + h - 4, x + w, y + h - 2, line);
        g.fill(x + 2, y + 4, x + 4, y + h - 4, line);
        g.blit(BUTTON, x + 7, y + 9, 12, 12, 5, 7, 6, 6, 13, 31);
        boolean opened = transition.wantsOpen();
        g.blit(BUTTON, x + (opened ? 4 : 5), y + 28, 16, 14, opened ? 12 : 4, 16, opened ? -8 : 8, 7, 13, 31);
        g.pose().popPose();
    }

    private void renderContent(GuiGraphics g, int mouseX, int mouseY, int shift) {
        g.fill(0, 0, screenW, screenH, PaladiumGui.BACKGROUND);
        PaladiumGui.frame(g, 0, 0, screenW, screenH);
        PaladiumGui.title(g, Component.translatable("screen.repalamod.config_panel"), LEFT, TOP, width());
        g.drawString(font, Component.translatable(live == null ? "screen.repalamod.hint" : "screen.repalamod.hint.live"), LEFT, TOP + 20, PaladiumGui.MUTED, false);
        g.enableScissor(shift, listTop(), screenW, listTop() + listHeight());
        Entry hovered = transition.isOpen() && !draggingBar ? at(mouseX, mouseY) : null;
        for (Entry entry : entries) {
            int y = y(entry);
            if (y + entry.height < listTop() || y > listTop() + listHeight()) continue;
            boolean lit = dragged == null ? entry == hovered : dragged == entry.rate;
            switch (entry.kind) {
                case SECTION -> PaladiumGui.label(g, entry.name, LEFT, y + 4, PaladiumGui.RED);
                case VERSION -> renderVersion(g, entry, y, mouseX, mouseY);
                case CHOICE -> {
                    if (lit) lit(g, entry, y);
                    g.drawString(font, entry.name, LEFT + INDENT, y + 4, PaladiumGui.WHITE, false);
                    arrows(g, entry, y + 15, answer(entry.choice, ""), PaladiumGui.WHITE, mouseX, mouseY);
                    info(g, entry, LEFT + INDENT, y + 33);
                }
                case SLIDER -> renderSlider(g, entry, y, lit);
                default -> renderSwitch(g, entry, y, lit, entry.kind == Kind.ADVANCED ? advanced : draft.is(entry.toggle));
            }
        }
        g.disableScissor();
        renderBar(g);
    }

    /** What the setting changes, in grey under its name. */
    private void info(GuiGraphics g, Entry entry, int x, int y) {
        for (int i = 0; i < entry.info.size(); i++) g.drawString(font, entry.info.get(i), x, y + i * LINE, PaladiumGui.MUTED, false);
    }

    private void lit(GuiGraphics g, Entry entry, int y) {
        g.fill(LEFT - 6, y, LEFT + width() + 4, y + entry.height - 1, LIT);
    }

    private void renderVersion(GuiGraphics g, Entry entry, int y, int mouseX, int mouseY) {
        PaladiumGui.label(g, Component.translatable("screen.repalamod.version"), LEFT, y + 4, PaladiumGui.RED);
        arrows(g, entry, y + 17, entry.name, draft.preset().equals(Profile.Draft.CUSTOM) ? PaladiumGui.ORANGE : PaladiumGui.WHITE, mouseX, mouseY);
        info(g, entry, LEFT, y + 37);
    }

    private void arrows(GuiGraphics g, Entry entry, int y, Component between, int color, int mouseX, int mouseY) {
        for (boolean next : new boolean[] {false, true}) {
            int x = arrowX(entry, next);
            boolean over = onArrow(entry, next, mouseX, mouseY);
            g.fill(x, y, x + 16, y + 15, over ? LIT : PaladiumGui.SLOT);
            PaladiumGui.outline(g, x, y, 16, 15, over ? PaladiumGui.SLOT_EDGE : PaladiumGui.EDGE);
            g.drawString(font, next ? ">" : "<", x + 6, y + 4, over ? PaladiumGui.WHITE : PaladiumGui.SLOT_EDGE, false);
        }
        g.drawString(font, between, arrowX(entry, false) + 85 - font.width(between) / 2, y + 4, color, false);
    }

    private void renderSwitch(GuiGraphics g, Entry entry, int y, boolean lit, boolean on) {
        if (lit) lit(g, entry, y);
        g.fill(LEFT, y + 3, LEFT + SWITCH_W, y + 12, on ? 0xFF1F7A35 : PaladiumGui.SLOT);
        PaladiumGui.outline(g, LEFT, y + 3, SWITCH_W, 9, on ? PaladiumGui.GREEN : SWITCH_OFF);
        int knob = LEFT + (on ? SWITCH_W - 9 : 2);
        g.fill(knob, y + 5, knob + 7, y + 10, on ? PaladiumGui.WHITE : SWITCH_OFF);
        g.drawString(font, entry.name, LEFT + INDENT, y + 4, on ? PaladiumGui.WHITE : PaladiumGui.SLOT_EDGE, false);
        info(g, entry, LEFT + INDENT, y + 14);
    }

    private void renderSlider(GuiGraphics g, Entry entry, int y, boolean lit) {
        if (lit) lit(g, entry, y);
        double value = draft.get(entry.rate);
        String text = String.format(Locale.ROOT, "x%.2f", value);
        g.drawString(font, text, LEFT, y + 4, value == 1 ? PaladiumGui.SLOT_EDGE : PaladiumGui.ORANGE, false);
        g.drawString(font, entry.name, LEFT + INDENT, y + 4, value > 0 ? PaladiumGui.WHITE : PaladiumGui.SLOT_EDGE, false);
        info(g, entry, LEFT + INDENT, y + 14);
        int left = LEFT + INDENT, line = y + 17 + entry.info.size() * LINE, filled = (int) Math.round(SLIDER_W * value / entry.rate.max);
        g.fill(left, line, left + SLIDER_W, line + 2, PaladiumGui.EDGE);
        g.fill(left, line, left + filled, line + 2, PaladiumGui.RED);
        int normal = left + (int) Math.round(SLIDER_W / entry.rate.max);
        g.fill(normal, line - 1, normal + 1, line + 3, PaladiumGui.SLOT_EDGE); // where x1 stands
        g.fill(left + filled - 1, line - 2, left + filled + 2, line + 4, PaladiumGui.WHITE);
    }

    private int thumb() {
        return Math.max(16, listHeight() * listHeight() / Math.max(1, length));
    }

    private void renderBar(GuiGraphics g) {
        if (hidden() == 0) return;
        int x = barX(), y = listTop() + (int) Math.round((listHeight() - thumb()) * scroll / hidden());
        g.fill(x, listTop(), x + 5, listTop() + listHeight(), PaladiumGui.SLOT);
        g.fill(x, y, x + 5, y + thumb(), draggingBar ? PaladiumGui.WHITE : PaladiumGui.MUTED);
    }

    // --- Mouse and keyboard ------------------------------------------------------------------------------------------

    /** Covers the screen under it from the moment it starts to open. */
    public boolean covers() {
        return !transition.isClosed();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (onButton(mouseX, mouseY)) {
            transition.toggle();
            click();
            return true;
        }
        if (transition.isOpen() && button == 0) press(mouseX, mouseY);
        return covers();
    }

    private void press(double mouseX, double mouseY) {
        if (hidden() > 0 && PaladiumGui.inside(mouseX, mouseY, barX() - 3, listTop(), 11, listHeight())) {
            draggingBar = true;
            dragBar(mouseY);
            return;
        }
        Entry entry = at(mouseX, mouseY);
        if (entry == null) return;
        switch (entry.kind) {
            case CHOICE -> {
                boolean next = onArrow(entry, true, mouseX, mouseY);
                if (!next && !onArrow(entry, false, mouseX, mouseY)) return;
                if (entry.choice == null) InterfaceSize.set(InterfaceSize.values()[(InterfaceSize.current().ordinal() + 1) % InterfaceSize.values().length]);
                else draft.edit(entry.choice, draft.get(entry.choice) + (next ? 1 : -1));
            }
            case VERSION -> {
                boolean next = onArrow(entry, true, mouseX, mouseY);
                if (!next && !onArrow(entry, false, mouseX, mouseY)) return;
                turn(next ? 1 : -1);
            }
            case SWITCH -> {
                draft.edit(entry.toggle, !draft.is(entry.toggle));
                if (live != null) live.accept(entry.toggle);
            }
            case ADVANCED -> advanced = !advanced;
            case SLIDER -> {
                dragged = entry.rate;
                dragRate(mouseX);
                return;
            }
            default -> {
                return;
            }
        }
        click();
        layout(screenW, screenH);
    }

    /** From changed settings, both arrows go back to a version: the first one or the last one. */
    private void turn(int step) {
        Preset[] all = Preset.values();
        int now = -1;
        for (Preset preset : all) if (preset.id().equals(draft.preset())) now = preset.ordinal();
        draft.load(all[now < 0 ? step > 0 ? 0 : all.length - 1 : Math.floorMod(now + step, all.length)]);
    }

    public boolean mouseReleased() {
        if (dragged != null) layout(screenW, screenH);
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
        double value = Mth.clamp((mouseX - LEFT - INDENT) / SLIDER_W, 0.0D, 1.0D) * dragged.max;
        value = Math.abs(value - 1) < dragged.max * 0.015D ? 1 : Math.round(value * 20) / 20.0D;
        if (value != draft.get(dragged)) draft.edit(dragged, value);
    }

    private void dragBar(double mouseY) {
        scrollTo((mouseY - listTop() - thumb() / 2.0D) / Math.max(1, listHeight() - thumb()) * hidden());
    }

    public boolean scroll(double delta) {
        if (transition.isOpen()) scrollTo(scroll - delta * STEP);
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
