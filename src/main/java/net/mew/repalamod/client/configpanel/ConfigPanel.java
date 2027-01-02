package net.mew.repalamod.client.configpanel;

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
import net.minecraft.util.FastColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The settings over the screen, but for a dark strip at the left where the screen under it still shows: the versions of
 * Paladium, then the switches in small cards that say what they are about, and the multipliers when they are asked for.
 */
public final class ConfigPanel {
    private static final ResourceLocation BUTTON = PaladiumGui.texture("config_panel_button");
    private static final int STRIP = 52, LEFT = STRIP + 24, CORNER = 3, TOP = 22, BOTTOM = 16, BAR = 5, LINE = 10, STEP = 30, SHADOW = 40;
    private static final int GAP = 8, PAD = 9, TWO_COLUMNS = 420, SWITCH_W = 22, INDENT = SWITCH_W + 8, CHIP_LEAST = 31, CHIP_MOST = 52, CHIP_GAP = 3, CHIP_H = 18, ARROWS = 150;
    private static final int LIT = 0xFF2B2930, OFF = 0xFF55555F, ON = 0xFFA5301A, ON_EDGE = 0xFFE0552B, GLASS = 0x8C;

    /** To the right, when the panel is open. */
    private static final String[] ARROW = {"   #  ", "   ## ", "######", "...###", "   #. ", "   .  "};

    private enum Kind { VERSION, GROUP, CARD, SWITCH, CHOICE, SLIDER }

    /** One thing of the list, {@code y} pixels under its top. {@code key} is what it sets, and what its animations go by. */
    private record Entry(Kind kind, Object key, Component name, List<FormattedCharSequence> info, int x, int y, int w, int h) {}

    /** The switch that shows the multipliers: it belongs to the panel, not to the world. */
    private static final Object ADVANCED = new Object();

    private final Profile.Draft draft;
    private final PanelTransition transition = new PanelTransition();
    private final Font font = Minecraft.getInstance().font;
    private final List<Entry> entries = new ArrayList<>();
    /** How far each switch is turned on, and how lit each thing under the mouse is, from 0 to 1. */
    private final Map<Object, Float> turned = new HashMap<>(), lit = new HashMap<>();
    private int screenW, screenH, length;
    private boolean advanced;
    private double scroll, shownScroll;
    private long last;
    private float step;
    @Nullable
    private Rate dragged;
    private boolean draggingBar;

    public ConfigPanel(Profile.Draft draft) {
        this.draft = draft;
    }

    // --- Places ------------------------------------------------------------------------------------------------------

    public void layout(int w, int h) {
        screenW = w;
        screenH = h;
        entries.clear();
        length = 0;
        List<FormattedCharSequence> about = font.split(Component.translatable("preset.repalamod." + draft.preset() + ".info"), width());
        int chips = 16 + chipRows() * (CHIP_H + 4);
        add(new Entry(Kind.VERSION, draft, Component.translatable("preset.repalamod." + draft.preset()), about, LEFT, 0, width(), chips + 14 + about.size() * LINE));
        for (Toggle.Group group : Toggle.Group.values()) {
            title("group.repalamod." + group.name().toLowerCase(Locale.ROOT));
            List<Card> cards = new ArrayList<>();
            for (Toggle.Topic topic : Toggle.Topic.values()) {
                if (topic.group != group) continue;
                Card card = new Card("topic.repalamod." + topic.id());
                if (topic == Toggle.Topic.JOBS) for (Choice choice : Choice.values()) card.keys.add(choice);
                card.keys.addAll(topic.toggles());
                cards.add(card);
            }
            place(cards);
        }
        title("group.repalamod.rates");
        Card first = new Card("topic.repalamod.advanced");
        first.keys.add(ADVANCED);
        List<Card> cards = new ArrayList<>(List.of(first));
        if (advanced) for (Rate.Group group : Rate.Group.values()) {
            Card card = new Card("topic.repalamod.rates_" + group.name().toLowerCase(Locale.ROOT));
            for (Rate rate : Rate.values()) if (rate.group == group) card.keys.add(rate);
            cards.add(card);
        }
        place(cards);
        scrollTo(scroll);
    }

    private record Card(String name, List<Object> keys) {
        Card(String name) {
            this(name, new ArrayList<>());
        }
    }

    private void add(Entry entry) {
        entries.add(entry);
        length = Math.max(length, entry.y + entry.h);
    }

    private void title(String name) {
        add(new Entry(Kind.GROUP, name, Component.translatable(name), List.of(), LEFT, length + 12, width(), 20));
    }

    /** Each card goes under the shorter of the two columns. */
    private void place(List<Card> cards) {
        int columns = width() >= TWO_COLUMNS ? 2 : 1, w = (width() - GAP * (columns - 1)) / columns;
        int[] bottoms = new int[columns];
        java.util.Arrays.fill(bottoms, length + 4);
        for (Card card : cards) {
            int column = columns == 2 && bottoms[1] < bottoms[0] ? 1 : 0;
            bottoms[column] += place(card, LEFT + column * (w + GAP), bottoms[column], w) + GAP;
        }
    }

    private int place(Card card, int x, int y, int w) {
        int inside = w - 2 * PAD, place = entries.size();
        List<FormattedCharSequence> about = font.split(Component.translatable(card.name + ".info"), inside);
        int bottom = y + PAD + 13 + about.size() * LINE + 4;
        for (Object key : card.keys) {
            Kind kind = key instanceof Choice ? Kind.CHOICE : key instanceof Rate ? Kind.SLIDER : Kind.SWITCH;
            List<FormattedCharSequence> info = font.split(Component.translatable(name(key) + (key instanceof Choice choice ? "." + answer(choice) : "") + ".info"), inside - INDENT);
            int h = (kind == Kind.CHOICE ? 36 : kind == Kind.SLIDER ? 25 : 17) + info.size() * LINE;
            add(new Entry(kind, key, Component.translatable(name(key)), info, x + PAD, bottom, inside, h));
            bottom += h + 2;
        }
        // under what it holds
        entries.add(place, new Entry(Kind.CARD, card.name, Component.translatable(card.name), about, x, y, w, bottom + PAD - 4 - y));
        length = Math.max(length, bottom + PAD - 4);
        return bottom + PAD - 4 - y;
    }

    private static String name(Object key) {
        if (key instanceof Toggle toggle) return "toggle.repalamod." + toggle.id();
        if (key instanceof Rate rate) return "rate.repalamod." + rate.id();
        if (key instanceof Choice choice) return "choice.repalamod." + choice.id();
        return "screen.repalamod.mode.advanced";
    }

    private String answer(Choice choice) {
        return choice.values.get(draft.get(choice));
    }

    private int width() {
        return barX() - 12 - LEFT;
    }

    /** Under the title and its line of text. */
    private int listTop() {
        return TOP + 36;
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
        return listTop() + entry.y - (int) Math.round(shownScroll);
    }

    /** At the right of the panel, beside the button. */
    private int barX() {
        return screenW - PanelTransition.BUTTON_W - 8 - BAR;
    }

    /** All the versions on one row, unless the screen is too narrow for it. */
    private int chipW() {
        return Mth.clamp((width() + CHIP_GAP) / Preset.values().length - CHIP_GAP, CHIP_LEAST, CHIP_MOST);
    }

    private int chipsInRow() {
        return Math.max(1, (width() + CHIP_GAP) / (chipW() + CHIP_GAP));
    }

    private int chipRows() {
        return Mth.positiveCeilDiv(Preset.values().length, chipsInRow());
    }

    private int chipX(Preset preset) {
        return LEFT + preset.ordinal() % chipsInRow() * (chipW() + CHIP_GAP);
    }

    private int chipY(Preset preset, int y) {
        return y + 15 + preset.ordinal() / chipsInRow() * (CHIP_H + 4);
    }

    private boolean inList(double mouseY) {
        return mouseY >= listTop() && mouseY < listTop() + listHeight();
    }

    @Nullable
    private Preset chipAt(double mouseX, double mouseY) {
        if (inList(mouseY)) for (Preset preset : Preset.values()) if (PaladiumGui.inside(mouseX, mouseY, chipX(preset), chipY(preset, y(entries.get(0))), chipW(), CHIP_H)) return preset;
        return null;
    }

    /** The two arrows round an answer. */
    private boolean onArrow(Entry entry, boolean next, double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, entry.x + INDENT + (next ? ARROWS - 16 : 0), y(entry) + 16, 16, 15);
    }

    /** What can be changed there: neither a card nor a title. */
    @Nullable
    private Entry at(double mouseX, double mouseY) {
        if (!inList(mouseY)) return null;
        for (Entry entry : entries) {
            if (entry.kind.ordinal() >= Kind.SWITCH.ordinal() && PaladiumGui.inside(mouseX, mouseY, entry.x - 4, y(entry), entry.w + 8, entry.h)) return entry;
        }
        return null;
    }

    private boolean onButton(double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, transition.buttonX(screenW), Math.round(transition.buttonY(screenH)), PanelTransition.BUTTON_W, PanelTransition.BUTTON_H);
    }

    // --- Drawing -----------------------------------------------------------------------------------------------------

    public void render(GuiGraphics g, int mouseX, int mouseY) {
        long now = Util.getMillis();
        transition.advance(now);
        // the part of the way made since the last image, the same at any frame rate
        step = last == 0 ? 1 : 1 - (float) Math.exp(-Math.min(100, now - last) / 70.0D);
        last = now;
        shownScroll = draggingBar || Math.abs(scroll - shownScroll) < 0.5D ? scroll : Mth.lerp(step, shownScroll, scroll);
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        float x = transition.panelX(screenW);
        if (x < screenW) {
            // what is left of the screen darkens as the panel comes in
            g.fill(0, 0, screenW, screenH, (int) (GLASS * (1 - x / screenW)) << 24);
            g.pose().pushPose();
            g.pose().translate(x, 0, 0);
            for (int i = 2; i <= SHADOW; i += 2) g.fill(STRIP - i, 0, STRIP + 2 - i, screenH, 0x60 * (SHADOW - i) / SHADOW << 24);
            renderContent(g, mouseX, mouseY, Mth.ceil(x));
            g.pose().popPose();
        }
        renderButton(g, ease(lit, transition, onButton(mouseX, mouseY)));
        g.pose().popPose();
    }

    /** Brings a value closer to 0 or 1. What has just appeared is there at once. */
    private float ease(Map<Object, Float> values, Object key, boolean up) {
        float aim = up ? 1 : 0, value = Mth.lerp(step, values.getOrDefault(key, aim), aim);
        if (Math.abs(aim - value) < 0.01F) value = aim;
        values.put(key, value);
        return value;
    }

    private static int mix(float part, int from, int to) {
        return FastColor.ARGB32.lerp(part, from, to);
    }

    private void renderButton(GuiGraphics g, float glow) {
        int x = transition.buttonX(screenW), y = 0, w = PanelTransition.BUTTON_W, h = PanelTransition.BUTTON_H;
        g.pose().pushPose();
        g.pose().translate(0, transition.buttonY(screenH), 0);
        g.fill(x + 2, y, x + w, y + h, PaladiumGui.BACKGROUND);
        g.fill(x, y + 2, x + w, y + h - 2, PaladiumGui.BACKGROUND);
        int line = mix(glow, PaladiumGui.EDGE, ON_EDGE);
        g.fill(x + 3, y + 2, x + w, y + 4, line);
        g.fill(x + 3, y + h - 4, x + w, y + h - 2, line);
        g.fill(x + 2, y + 4, x + 4, y + h - 4, line);
        g.blit(BUTTON, x + 7, y + 9, 12, 12, 5, 7, 6, 6, 13, 31);
        // as large as the logo, and made of the same pixels
        for (int row = 0; row < ARROW.length; row++) for (int column = 0; column < 6; column++) {
            char pixel = ARROW[row].charAt(transition.wantsOpen() ? column : 5 - column);
            if (pixel != ' ') g.fill(x + 7 + 2 * column, y + 28 + 2 * row, x + 9 + 2 * column, y + 30 + 2 * row, pixel == '#' ? PaladiumGui.WHITE : PaladiumGui.SLOT_EDGE);
        }
        g.pose().popPose();
    }

    private void renderContent(GuiGraphics g, int mouseX, int mouseY, int shift) {
        // the two corners towards the strip are cut
        for (int i = 0; i < CORNER; i++) g.fill(STRIP + i, CORNER - i, STRIP + i + 1, screenH - CORNER + i, PaladiumGui.BACKGROUND);
        g.fill(STRIP + CORNER, 0, screenW, screenH, PaladiumGui.BACKGROUND);
        PaladiumGui.frame(g, STRIP, 0, screenW - STRIP, screenH);
        PaladiumGui.title(g, Component.translatable("screen.repalamod.config_panel"), LEFT, TOP, width());
        g.drawString(font, font.substrByWidth(Component.translatable("screen.repalamod.hint"), width()).getString(), LEFT, TOP + 19, PaladiumGui.MUTED, false);
        g.enableScissor(shift + STRIP, listTop(), shift + screenW, listTop() + listHeight());
        boolean free = transition.isOpen() && !draggingBar;
        Entry hovered = free ? at(mouseX, mouseY) : null;
        for (Entry entry : entries) {
            int y = y(entry);
            float glow = entry.kind.ordinal() < Kind.SWITCH.ordinal() ? 0 : ease(lit, entry.key, dragged == null ? entry == hovered : dragged == entry.key);
            float on = entry.kind == Kind.SWITCH ? ease(turned, entry.key, isOn(entry.key)) : 0;
            if (y + entry.h < listTop() || y > listTop() + listHeight()) continue;
            if (glow > 0) g.fill(entry.x - 4, y, entry.x + entry.w + 4, y + entry.h, mix(glow, PaladiumGui.PANEL, LIT));
            switch (entry.kind) {
                case VERSION -> renderVersion(g, entry, y, free ? chipAt(mouseX, mouseY) : null);
                case GROUP -> {
                    PaladiumGui.title(g, entry.name, entry.x, y + 2, entry.w, PaladiumGui.WHITE, PaladiumGui.DIM);
                    int line = entry.x + Math.min(entry.w, PaladiumGui.titleWidth(entry.name)) + 8;
                    if (line < entry.x + entry.w) g.fill(line, y + 9, entry.x + entry.w, y + 10, PaladiumGui.EDGE);
                }
                case CARD -> {
                    g.fill(entry.x, y, entry.x + entry.w, y + entry.h, PaladiumGui.PANEL);
                    PaladiumGui.outline(g, entry.x, y, entry.w, entry.h, PaladiumGui.EDGE);
                    g.fill(entry.x, y, entry.x + 2, y + entry.h, ON);
                    PaladiumGui.label(g, entry.name, entry.x + PAD, y + PAD, PaladiumGui.RED);
                    info(g, entry, entry.x + PAD, y + PAD + 12);
                }
                case SWITCH -> renderSwitch(g, entry, y, on);
                case CHOICE -> renderChoice(g, entry, y, mouseX, mouseY);
                case SLIDER -> renderSlider(g, entry, y);
            }
        }
        g.disableScissor();
        renderBar(g, free && PaladiumGui.inside(mouseX, mouseY, barX() - 3, listTop(), BAR + 6, listHeight()));
    }

    private boolean isOn(Object key) {
        return key instanceof Toggle toggle ? draft.is(toggle) : advanced;
    }

    /** What the setting changes, in grey under its name. */
    private void info(GuiGraphics g, Entry entry, int x, int y) {
        for (int i = 0; i < entry.info.size(); i++) g.drawString(font, entry.info.get(i), x, y + i * LINE, PaladiumGui.MUTED, false);
    }

    /** One button for each version, and under them what the chosen one brings. */
    private void renderVersion(GuiGraphics g, Entry entry, int y, @Nullable Preset hovered) {
        PaladiumGui.label(g, Component.translatable("screen.repalamod.version"), LEFT, y + 2, PaladiumGui.RED);
        int w = chipW();
        for (Preset preset : Preset.values()) {
            int x = chipX(preset), top = chipY(preset, y);
            float on = ease(turned, preset, preset.id().equals(draft.preset())), glow = ease(lit, preset, preset == hovered);
            g.fill(x, top, x + w, top + CHIP_H, mix(on, mix(glow, PaladiumGui.SLOT, LIT), ON));
            PaladiumGui.outline(g, x, top, w, CHIP_H, mix(Math.max(on, glow), PaladiumGui.EDGE, ON_EDGE));
            Component name = Component.literal(preset.label());
            g.drawString(font, name, x + (w - font.width(name) + 1) / 2, top + 5, mix(Math.max(on, glow), PaladiumGui.SLOT_EDGE, PaladiumGui.WHITE), false);
        }
        int under = y + 16 + chipRows() * (CHIP_H + 4);
        g.drawString(font, entry.name, LEFT, under, Profile.Draft.CUSTOM.equals(draft.preset()) ? PaladiumGui.ORANGE : PaladiumGui.WHITE, false);
        info(g, entry, LEFT, under + 12);
    }

    private void renderChoice(GuiGraphics g, Entry entry, int y, int mouseX, int mouseY) {
        int left = entry.x + INDENT;
        g.drawString(font, entry.name, left, y + 4, PaladiumGui.WHITE, false);
        for (boolean next : new boolean[] {false, true}) {
            int x = left + (next ? ARROWS - 16 : 0);
            float glow = ease(lit, name(entry.key) + next, onArrow(entry, next, mouseX, mouseY));
            g.fill(x, y + 16, x + 16, y + 31, mix(glow, PaladiumGui.SLOT, ON));
            PaladiumGui.outline(g, x, y + 16, 16, 15, mix(glow, PaladiumGui.EDGE, ON_EDGE));
            g.drawString(font, next ? ">" : "<", x + 6, y + 20, mix(glow, PaladiumGui.SLOT_EDGE, PaladiumGui.WHITE), false);
        }
        Component answer = Component.translatable(name(entry.key) + "." + answer((Choice) entry.key));
        g.drawString(font, answer, left + (ARROWS - font.width(answer)) / 2, y + 20, PaladiumGui.WHITE, false);
        info(g, entry, left, y + 35);
    }

    /** The knob slides from one end to the other, and the colour comes with it. */
    private void renderSwitch(GuiGraphics g, Entry entry, int y, float on) {
        int x = entry.x, top = y + 3;
        g.fill(x, top, x + SWITCH_W, top + 10, mix(on, PaladiumGui.SLOT, ON));
        PaladiumGui.outline(g, x, top, SWITCH_W, 10, mix(on, OFF, ON_EDGE));
        g.pose().pushPose();
        g.pose().translate(x + 2 + on * (SWITCH_W - 11), 0, 0);
        g.fill(0, top + 2, 7, top + 8, mix(on, OFF, PaladiumGui.WHITE));
        g.pose().popPose();
        g.drawString(font, entry.name, x + INDENT, y + 4, mix(on, PaladiumGui.SLOT_EDGE, PaladiumGui.WHITE), false);
        info(g, entry, x + INDENT, y + 15);
    }

    private static int sliderW(Entry entry) {
        return entry.w - INDENT - 6;
    }

    private void renderSlider(GuiGraphics g, Entry entry, int y) {
        Rate rate = (Rate) entry.key;
        double value = draft.get(rate);
        String text = String.format(Locale.ROOT, "x%.2f", value);
        g.drawString(font, text, entry.x - 2, y + 4, value == 1 ? PaladiumGui.SLOT_EDGE : PaladiumGui.ORANGE, false);
        g.drawString(font, entry.name, entry.x + INDENT, y + 4, value > 0 ? PaladiumGui.WHITE : PaladiumGui.SLOT_EDGE, false);
        info(g, entry, entry.x + INDENT, y + 14);
        int left = entry.x + INDENT, line = y + 17 + entry.info.size() * LINE, w = sliderW(entry), filled = (int) Math.round(w * value / rate.max);
        g.fill(left, line, left + w, line + 2, PaladiumGui.EDGE);
        g.fill(left, line, left + filled, line + 2, ON_EDGE);
        int normal = left + (int) Math.round(w / rate.max);
        g.fill(normal, line - 1, normal + 1, line + 3, PaladiumGui.SLOT_EDGE); // where x1 stands
        g.fill(left + filled - 1, line - 2, left + filled + 2, line + 4, PaladiumGui.WHITE);
    }

    private int thumb() {
        return Math.max(16, listHeight() * listHeight() / Math.max(1, length));
    }

    private void renderBar(GuiGraphics g, boolean hovered) {
        if (hidden() == 0) return;
        float glow = ease(lit, this, hovered || draggingBar);
        int x = barX(), y = listTop() + (int) Math.round((listHeight() - thumb()) * Math.min(1, shownScroll / hidden()));
        g.fill(x, listTop(), x + BAR, listTop() + listHeight(), PaladiumGui.SLOT);
        g.fill(x, y, x + BAR, y + thumb(), mix(glow, ON, ON_EDGE));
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
        if (hidden() > 0 && PaladiumGui.inside(mouseX, mouseY, barX() - 3, listTop(), BAR + 6, listHeight())) {
            draggingBar = true;
            dragBar(mouseY);
            return;
        }
        Preset preset = chipAt(mouseX, mouseY);
        Entry entry = at(mouseX, mouseY);
        if (preset != null) {
            draft.load(preset);
        } else if (entry == null) {
            return;
        } else if (entry.key instanceof Rate rate) {
            dragged = rate;
            dragRate(mouseX);
            return;
        } else if (entry.key instanceof Choice choice) {
            boolean next = onArrow(entry, true, mouseX, mouseY);
            if (!next && !onArrow(entry, false, mouseX, mouseY)) return;
            draft.edit(choice, draft.get(choice) + (next ? 1 : -1));
        } else if (entry.key instanceof Toggle toggle) {
            draft.edit(toggle, !draft.is(toggle));
        } else {
            advanced = !advanced;
        }
        click();
        layout(screenW, screenH);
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
        for (Entry entry : entries) {
            if (entry.key != dragged) continue;
            double value = Mth.clamp((mouseX - entry.x - INDENT) / sliderW(entry), 0.0D, 1.0D) * dragged.max;
            value = Math.abs(value - 1) < dragged.max * 0.015D ? 1 : Math.round(value * 20) / 20.0D;
            if (value != draft.get(dragged)) draft.edit(dragged, value);
        }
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
