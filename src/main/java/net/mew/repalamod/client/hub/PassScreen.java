package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.content.quest.SeasonPass;
import net.mew.repalamod.content.quest.SeasonPass.Gift;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The pass of the month: the next step and the quests over its picture, the steps seven by seven below. */
public class PassScreen extends HubScreen {
    private static final int SHOWN = 7, CELL_X = 46, CELL_W = 50, PITCH = 53, HEAD_Y = 112, FIRST_Y = 120, SECOND_Y = 168, CELL_H = 45;
    private static SeasonPass.View view = new SeasonPass.View(0, 0, 0, List.of(), CommonComponents.EMPTY);
    private int page = -1;

    public PassScreen() {
        super(Hub.Page.PASS, 420, 231);
    }

    static void receive(SeasonPass.View received) {
        view = received;
        if (!(Minecraft.getInstance().screen instanceof PassScreen screen)) return;
        if (screen.page < 0) screen.page = Math.min(pages() - 1, step() / SHOWN);
        if (!received.message().getString().isEmpty()) screen.message = received.message();
    }

    private static int pages() {
        return Math.max(1, (view.gifts().size() + SHOWN - 1) / SHOWN);
    }

    private static int step() {
        return view.points() / SeasonPass.STEP;
    }

    @Override
    protected void init() {
        ask(Action.SHOW, "", 0, 0);
        if (Profiles.current().is(Toggle.QUESTS)) QuestScreen.refresh();
    }

    @Override
    protected void frame(GuiGraphics g, int x, int y) {
        PaladiumGui.sprite(g, "menu/pass_background", x, y, windowWidth, windowHeight);
        PaladiumGui.outline(g, x - 1, y - 1, windowWidth + 2, windowHeight + 2, 0xFF111111);
    }

    @Override
    protected int closeX() {
        return windowWidth - 15;
    }

    @Override
    protected int closeY() {
        return 4;
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        PaladiumGui.sprite(g, "menu/recube", x + 9, y + 4, 14, 14);
        PaladiumGui.title(g, Component.translatable("pass.repalamod.title"), x + 10, y + 22, 180, PaladiumGui.WHITE, 0xFF3A3A3A);
        PaladiumGui.title(g, Component.translatable("pass.repalamod.season", Component.translatable("month.repalamod." + java.time.LocalDate.now().getMonthValue())), x + 10, y + 42, 180);
        g.drawString(font, Component.translatable("pass.repalamod.days", view.days()), x + 10, y + 64, 0xFFB1B5BC, true);
        if (view.gifts().isEmpty()) return;
        int steps = view.gifts().size(), step = step();
        boolean full = step >= steps;

        g.fill(x + 204, y, x + 288, y + 88, 0xFF222427);
        PaladiumWidgets.small(g, Component.translatable("pass.repalamod.next"), x + 210, y + 6, 0.75F, PaladiumGui.WHITE);
        if (!full) {
            Gift next = view.gifts().get(step);
            PaladiumWidgets.small(g, Component.translatable("pass.repalamod.number", step + 1), x + 210, y + 15, 0.65F, PaladiumGui.MUTED);
            g.pose().pushPose();
            g.pose().translate(x + 230, y + 27, 0);
            g.pose().scale(2, 2, 1);
            g.renderItem(next.item(), 0, 0);
            g.renderItemDecorations(font, next.item(), 0, 0);
            g.pose().popPose();
            Component name = next.item().getHoverName();
            float scale = Math.min(0.75F, 78.0F / font.width(name));
            PaladiumWidgets.small(g, name, x + 246 - font.width(name) * scale / 2, y + 68, scale, PaladiumGui.WHITE);
        } else {
            PaladiumGui.centeredLabel(g, Component.translatable("pass.repalamod.full"), x + 246, y + 42, PaladiumGui.GREEN);
        }

        g.fill(x + 291, y, x + 420, y + 88, 0xFF222427);
        PaladiumWidgets.small(g, Component.translatable("screen.repalamod.quests"), x + 297, y + 6, 0.75F, PaladiumGui.WHITE);
        if (Profiles.current().is(Toggle.QUESTS)) quests(g, x + 297, y + 19, mouseX, mouseY);
        else PaladiumWidgets.smallLines(g, Component.translatable("pass.repalamod.how"), x + 297, y + 20, 116, 0.75F, 3, PaladiumGui.MUTED);

        g.fill(x, y + 91, x + windowWidth, y + 109, 0xB0101114);
        PaladiumGui.label(g, Component.translatable("pass.repalamod.number", Math.min(step, steps)), x + 12, y + 98, PaladiumGui.WHITE);
        g.fill(x + 72, y + 96, x + 210, y + 104, 0xFF0F1012);
        g.fill(x + 72, y + 96, x + 72 + (full ? 138 : 138 * (view.points() % SeasonPass.STEP) / SeasonPass.STEP), y + 104, PaladiumGui.RED);
        PaladiumGui.centeredLabel(g, full ? Component.translatable("pass.repalamod.full") : Component.literal(view.points() % SeasonPass.STEP + " / " + SeasonPass.STEP), x + 141, y + 98, PaladiumGui.WHITE);
        if (!full) PaladiumGui.label(g, Component.translatable("pass.repalamod.number", step + 1), x + 215, y + 98, PaladiumGui.SLOT_EDGE);
        PaladiumWidgets.button(g, Component.translatable("pass.repalamod.take"), x + 332, y + 93, 79, 14, mouseX, mouseY, view.ready(), PaladiumWidgets.Look.GOLD);

        side(g, "pass.repalamod.gift", x + 11, y + FIRST_Y, 0xFFB36A12, 0xFF2B1A05);
        PaladiumGui.sprite(g, "menu/sparkle", x + 20, y + FIRST_Y + 9, 14, 14);
        side(g, "pass.repalamod.money", x + 11, y + SECOND_Y, 0xFF33363B, 0xFF1A1C1F);
        PaladiumGui.sprite(g, "menu/dollar", x + 20, y + SECOND_Y + 13, 14, 8);
        Gift over = null;
        int overStep = 0, first = Math.max(0, page) * SHOWN;
        for (int i = first; i < Math.min(steps, first + SHOWN); i++) {
            int left = x + CELL_X + (i - first) * PITCH;
            boolean reached = view.reached(i), taken = view.taken(i);
            Gift gift = view.gifts().get(i);
            g.fill(left, y + HEAD_Y, left + CELL_W, y + HEAD_Y + 6, reached ? PaladiumGui.RED : 0xFF2A2C31);
            PaladiumWidgets.small(g, Component.literal(String.valueOf(i + 1)), left + CELL_W / 2.0F - 3, y + HEAD_Y + 1, 0.6F, reached ? PaladiumGui.WHITE : PaladiumGui.MUTED);
            cell(g, left, y + FIRST_Y, 0xFF6B4110, 0xFF1E1406, reached, taken);
            g.pose().pushPose();
            g.pose().translate(left + 13, y + FIRST_Y + 9, 0);
            g.pose().scale(1.5F, 1.5F, 1);
            g.renderItem(gift.item(), 0, 0);
            g.renderItemDecorations(font, gift.item(), 0, 0);
            g.pose().popPose();
            cell(g, left, y + SECOND_Y, 0xFF33363B, 0xFF1A1C1F, reached && gift.money() > 0, taken && gift.money() > 0);
            if (gift.money() > 0) {
                PaladiumGui.sprite(g, "menu/dollar", left + 14, y + SECOND_Y + 10, 22, 12);
                Component money = Economy.text(gift.money());
                PaladiumWidgets.small(g, money, left + CELL_W / 2.0F - font.width(money) * 0.35F, y + SECOND_Y + 28, 0.7F, PaladiumGui.WHITE);
            }
            if (taken) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 220);
                g.fill(left + 1, y + FIRST_Y + 1, left + CELL_W - 1, y + FIRST_Y + CELL_H - 1, 0xA0101010);
                g.drawCenteredString(font, "\u2714", left + CELL_W / 2, y + FIRST_Y + 18, PaladiumGui.GREEN);
                g.pose().popPose();
            }
            if (!PaladiumGui.inside(mouseX, mouseY, left, y + HEAD_Y, CELL_W, SECOND_Y + CELL_H - HEAD_Y)) continue;
            over = gift;
            overStep = i + 1;
        }
        int middle = x + windowWidth / 2;
        PaladiumWidgets.iconButton(g, "menu/left", middle - 28, y + 217, 11, 11, 3, mouseX, mouseY, page > 0);
        PaladiumGui.centeredLabel(g, Component.literal((Math.max(0, page) + 1) + "/" + pages()), middle, y + 220, PaladiumGui.WHITE);
        PaladiumWidgets.iconButton(g, "menu/right", middle + 17, y + 217, 11, 11, 3, mouseX, mouseY, page < pages() - 1);
        if (over == null) return;
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("pass.repalamod.number", overStep).withStyle(ChatFormatting.GOLD));
        lines.add(Component.literal(over.item().getCount() + " x ").append(over.item().getHoverName()));
        if (over.money() > 0) lines.add(Economy.text(over.money()).withStyle(ChatFormatting.GREEN));
        g.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
    }

    private void quests(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        var quests = QuestScreen.view().quests();
        for (int i = 0; i < quests.size(); i++) {
            var quest = quests.get(i);
            int row = y + i * 18;
            g.fill(x, row, x + 8, row + 7, PaladiumGui.ORANGE);
            PaladiumWidgets.small(g, Component.translatable("pass.repalamod.daily"), x + 2.5F, row + 1, 0.6F, PaladiumGui.WHITE);
            String count = Math.min(quest.done(), quest.goal()) + "/" + quest.goal();
            PaladiumWidgets.smallLines(g, Component.translatable("contract.repalamod." + quest.kind().id(), quest.goal()), x + 11, row + 1, 76, 0.6F, 2, quest.paid() ? PaladiumGui.MUTED : PaladiumGui.WHITE);
            PaladiumWidgets.small(g, Component.literal(count), x + 116 - font.width(count) * 0.6F, row + 1, 0.6F, quest.finished() ? PaladiumGui.GREEN : 0xFFB1B5BC);
        }
        PaladiumWidgets.button(g, Component.translatable("pass.repalamod.see"), x + 78, y + 56, 38, 10, mouseX, mouseY, true, PaladiumWidgets.Look.RED);
    }

    private static void side(GuiGraphics g, String key, int x, int y, int top, int bottom) {
        g.fillGradient(x, y, x + 32, y + CELL_H, bottom, top);
        PaladiumWidgets.small(g, Component.translatable(key), x + 16 - net.minecraft.client.Minecraft.getInstance().font.width(Component.translatable(key)) * 0.325F, y + 30, 0.65F, PaladiumGui.WHITE);
    }

    private static void cell(GuiGraphics g, int x, int y, int bottom, int top, boolean reached, boolean taken) {
        g.fillGradient(x, y, x + CELL_W, y + CELL_H, top, bottom);
        if (reached) PaladiumGui.outline(g, x, y, CELL_W, CELL_H, taken ? 0xFF2E6B2E : PaladiumGui.RED);
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        int middle = x + windowWidth / 2;
        if (view.ready() && PaladiumGui.inside(mouseX, mouseY, x + 332, y + 93, 79, 14)) ask(Action.TAKE, "", 0, 0);
        else if (page > 0 && PaladiumGui.inside(mouseX, mouseY, middle - 28, y + 217, 11, 11)) page--;
        else if (page < pages() - 1 && PaladiumGui.inside(mouseX, mouseY, middle + 17, y + 217, 11, 11)) page++;
        else if (Profiles.current().is(Toggle.QUESTS) && PaladiumGui.inside(mouseX, mouseY, x + 375, y + 75, 38, 10)) minecraft.setScreen(new QuestScreen());
        else return false;
        return true;
    }

    @Override
    protected void wheel(double mouseX, double mouseY, int way) {
        page = Math.max(0, Math.min(pages() - 1, page + way));
    }
}
