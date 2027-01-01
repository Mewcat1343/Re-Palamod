package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.Heads;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.content.quest.Ranking;
import net.mew.repalamod.content.quest.Ranking.Board;
import net.mew.repalamod.content.quest.Ranking.Line;
import net.mew.repalamod.profile.Profiles;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** The boards in a bar above the window, the ten best of the chosen one, and one's own place at the bottom. */
public class RankingScreen extends HubScreen {
    private static final int BAR = 17, TOP = 66, ROW = 11;
    private static final int[] METALS = {0xFFFFC83D, 0xFFC9CED6, 0xFFCD7F42};
    private static Board board = Board.KILLS;
    private static boolean opened;
    private static Ranking.View view = new Ranking.View(0, List.of(), 0, Component.empty());

    public RankingScreen() {
        super(Hub.Page.RANKING, 330, 222);
    }

    static void receive(Ranking.View received) {
        view = received;
    }

    private static List<Board> boards() {
        return Stream.of(Board.values()).filter(each -> each.in(Profiles.current())).toList();
    }

    private static Component name(Board board) {
        return Component.translatable("ranking.repalamod." + board.name().toLowerCase(Locale.ROOT));
    }

    @Override
    protected void init() {
        if (!opened || !boards().contains(board)) board = boards().get(0);
        opened = true;
        ask(Action.SHOW, "", board.ordinal(), 0);
    }

    @Override
    protected void frame(GuiGraphics g, int x, int y) {
        PaladiumGui.frame(g, x, y + BAR, windowWidth, windowHeight - BAR);
        PaladiumGui.title(g, title, x + 21, y + BAR + 14, 150);
    }

    @Override
    protected int closeY() {
        return BAR + 16;
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        List<Board> boards = boards();
        int tab = (windowWidth - 16) / boards.size();
        for (int i = 0; i < boards.size(); i++) PaladiumWidgets.tab(g, name(boards.get(i)), x + 9 + i * tab, y, tab - 2, BAR + 2, boards.get(i) == board, mouseX, mouseY);
        int left = x + 14, w = windowWidth - 28;
        PaladiumWidgets.small(g, Component.translatable("screen.repalamod.ranking.place"), left + 6, y + TOP - 11, 0.8F, PaladiumGui.MUTED);
        PaladiumWidgets.small(g, Component.translatable("screen.repalamod.ranking.player"), left + 54, y + TOP - 11, 0.8F, PaladiumGui.MUTED);
        Component score = name(board);
        PaladiumWidgets.small(g, score, left + w - 6 - font.width(score) * 0.8F, y + TOP - 11, 0.8F, PaladiumGui.MUTED);
        boolean here = view.board() == board.ordinal();
        for (int i = 0; i < Ranking.LINES; i++) {
            g.fill(left, y + TOP + i * ROW, left + w, y + TOP + (i + 1) * ROW - 1, i % 2 == 0 ? 0xFF232228 : PaladiumGui.PANEL);
            if (here && i < view.lines().size()) line(g, i + 1, view.lines().get(i), left, y + TOP + i * ROW + 1, w, i + 1 == view.own());
        }
        if (here && view.lines().isEmpty()) g.drawCenteredString(font, Component.translatable("ranking.repalamod.nobody"), x + windowWidth / 2, y + TOP + 5 * ROW - 4, PaladiumGui.MUTED);

        int own = y + windowHeight - 35;
        g.fill(left, own, left + w, own + 20, 0xFF40404D);
        g.fill(left + 6, own - 4, left + 34, own + 5, 0xFF323232);
        PaladiumWidgets.small(g, Component.translatable("ranking.repalamod.you"), left + 10, own - 2, 0.7F, PaladiumGui.SLOT_EDGE);
        if (here && view.own() > 0) line(g, view.own(), new Line(minecraft.player.getGameProfile().getName(), minecraft.player.getGameProfile().getName(), view.ownValue()), left, own + 8, w, true);
    }

    private void line(GuiGraphics g, int place, Line line, int x, int y, int w, boolean own) {
        int color = place <= METALS.length ? METALS[place - 1] : own ? PaladiumGui.WHITE : PaladiumGui.SLOT_EDGE;
        g.drawString(font, "#" + place, x + 6, y, color, false);
        Heads.draw(g, line.head(), x + 40, y - 1, 9);
        int width = font.width(line.value());
        g.drawString(font, font.plainSubstrByWidth(line.name(), w - 68 - width), x + 54, y, own ? PaladiumGui.ORANGE : PaladiumGui.WHITE, false);
        g.drawString(font, line.value(), x + w - 6 - width, y, color, false);
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        List<Board> boards = boards();
        int tab = (windowWidth - 16) / boards.size();
        for (int i = 0; i < boards.size(); i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, x + 9 + i * tab, y, tab - 2, BAR)) continue;
            board = boards.get(i);
            ask(Action.SHOW, "", board.ordinal(), 0);
            return true;
        }
        return false;
    }
}
