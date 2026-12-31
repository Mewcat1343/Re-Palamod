package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.content.quest.SeasonPass;
import net.mew.repalamod.content.quest.SeasonPass.Gift;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The steps of the month, ten in a row, and one button for all that is ready. */
public class PassScreen extends HubScreen {
    private static final int COLUMNS = 10, TOP = 66, CELL = 28, ROW = 35, BUTTON = 110;
    private static SeasonPass.View view = new SeasonPass.View(0, 0, 0, List.of(), CommonComponents.EMPTY);

    public PassScreen() {
        super(Hub.Page.PASS);
    }

    static void receive(SeasonPass.View received) {
        view = received;
        if (Minecraft.getInstance().screen instanceof PassScreen screen && !received.message().getString().isEmpty()) screen.message = received.message();
    }

    @Override
    protected void init() {
        ask(Action.SHOW, "", 0, 0);
    }

    private static int cellX(int x, int i) {
        return x + 25 + i % COLUMNS * CELL;
    }

    private static int cellY(int y, int i) {
        return y + TOP + i / COLUMNS * ROW;
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        Component days = Component.translatable("pass.repalamod.days", view.days());
        g.drawString(font, days, x + WIDTH - 36 - font.width(days), y + 18, PaladiumGui.MUTED, false);
        int steps = view.gifts().size(), step = view.points() / SeasonPass.STEP, w = COLUMNS * CELL - 2;
        boolean full = step >= steps;
        g.drawString(font, Component.translatable("pass.repalamod.at", step, steps), x + 25, y + 41, PaladiumGui.WHITE, false);
        Component points = full ? Component.translatable("pass.repalamod.full") : Component.literal(view.points() % SeasonPass.STEP + "/" + SeasonPass.STEP);
        g.drawString(font, points, x + 25 + w - font.width(points), y + 41, full ? PaladiumGui.GREEN : PaladiumGui.SLOT_EDGE, false);
        g.fill(x + 25, y + 53, x + 25 + w, y + 58, PaladiumGui.DIM);
        g.fill(x + 25, y + 53, x + 25 + (full ? w : w * (view.points() % SeasonPass.STEP) / SeasonPass.STEP), y + 58, PaladiumGui.ORANGE);
        Gift over = null;
        int overStep = 0;
        for (int i = 0; i < steps; i++) {
            int left = cellX(x, i), top = cellY(y, i);
            boolean reached = view.reached(i), taken = view.taken(i);
            g.fill(left, top, left + CELL - 2, top + ROW - 3, reached && !taken ? 0xFF3A2A18 : PaladiumGui.PANEL);
            PaladiumGui.outline(g, left, top, CELL - 2, ROW - 3, taken ? PaladiumGui.GREEN : reached ? PaladiumGui.ORANGE : PaladiumGui.EDGE);
            Gift gift = view.gifts().get(i);
            g.renderItem(gift.item(), left + 5, top + 3);
            g.renderItemDecorations(font, gift.item(), left + 5, top + 3);
            // over the picture of the item, which is drawn in front of the rest
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            if (!reached || taken) g.fill(left + 1, top + 1, left + CELL - 3, top + 21, 0x90161519);
            g.drawCenteredString(font, taken ? "✔" : String.valueOf(i + 1), left + CELL / 2 - 1, top + 22, taken ? PaladiumGui.GREEN : reached ? PaladiumGui.ORANGE : PaladiumGui.MUTED);
            g.pose().popPose();
            if (!PaladiumGui.inside(mouseX, mouseY, left, top, CELL - 2, ROW - 3)) continue;
            over = gift;
            overStep = i + 1;
        }
        button(g, Component.translatable("pass.repalamod.take"), x + 25 + w - BUTTON, y + TOP + 3 * ROW + 2, BUTTON, 16, mouseX, mouseY, view.ready());
        if (view.message().getString().isEmpty()) g.drawString(font, font.plainSubstrByWidth(Component.translatable("pass.repalamod.how").getString(), w - BUTTON - 6), x + 25, y + TOP + 3 * ROW + 6, PaladiumGui.MUTED, false);
        if (over == null) return;
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("pass.repalamod.number", overStep).withStyle(ChatFormatting.GOLD));
        lines.add(Component.literal(over.item().getCount() + " x ").append(over.item().getHoverName()));
        if (over.money() > 0) lines.add(Economy.text(over.money()).withStyle(ChatFormatting.GREEN));
        g.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        int w = COLUMNS * CELL - 2;
        if (!view.ready() || !PaladiumGui.inside(mouseX, mouseY, x + 25 + w - BUTTON, y + TOP + 3 * ROW + 2, BUTTON, 16)) return false;
        ask(Action.TAKE, "", 0, 0);
        return true;
    }
}
