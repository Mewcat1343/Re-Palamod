package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.PaladiumGui;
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

/** The boards on the left, the ten best of the chosen one on the right and one's own place under them. */
public class RankingScreen extends HubScreen {
    private static final int LEFT = 86, LIST_X = 118, TOP = 42, ROW = 14, TAB = 20;
    private static final int[] METALS = {0xFFFFC83D, 0xFFC9CED6, 0xFFCD7F42};
    private static Board board = Board.KILLS;
    private static boolean opened;
    private static Ranking.View view = new Ranking.View(0, List.of(), 0, Component.empty());

    public RankingScreen() {
        super(Hub.Page.RANKING);
    }

    static void receive(Ranking.View received) {
        view = received;
    }

    private static List<Board> boards() {
        return Stream.of(Board.values()).filter(each -> each.in(Profiles.current())).toList();
    }

    @Override
    protected void init() {
        if (!opened || !boards().contains(board)) board = boards().get(0);
        opened = true;
        ask(Action.SHOW, "", board.ordinal(), 0);
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        List<Board> boards = boards();
        for (int i = 0; i < boards.size(); i++) {
            int top = y + TOP + i * TAB;
            boolean chosen = boards.get(i) == board, over = PaladiumGui.inside(mouseX, mouseY, x + 22, top, LEFT, TAB - 3);
            g.fill(x + 22, top, x + 22 + LEFT, top + TAB - 3, chosen ? PaladiumGui.RED : over ? PaladiumGui.DIM : PaladiumGui.PANEL);
            g.drawString(font, font.plainSubstrByWidth(Component.translatable("ranking.repalamod." + boards.get(i).name().toLowerCase(Locale.ROOT)).getString(), LEFT - 10), x + 28, top + 5, PaladiumGui.WHITE, false);
        }
        int w = WIDTH - LIST_X - 20, h = Ranking.LINES * ROW + 4;
        g.fill(x + LIST_X, y + TOP, x + LIST_X + w, y + TOP + h, PaladiumGui.PANEL);
        PaladiumGui.outline(g, x + LIST_X, y + TOP, w, h, PaladiumGui.EDGE);
        if (view.board() != board.ordinal()) return;
        if (view.lines().isEmpty()) g.drawCenteredString(font, Component.translatable("ranking.repalamod.nobody"), x + LIST_X + w / 2, y + TOP + h / 2 - 4, PaladiumGui.MUTED);
        for (int i = 0; i < view.lines().size(); i++) line(g, i + 1, view.lines().get(i), x + LIST_X + 6, y + TOP + 5 + i * ROW, w - 12, i + 1 == view.own());
        if (view.own() > 0) line(g, view.own(), new Line(Component.translatable("ranking.repalamod.you").getString(), view.ownValue()), x + LIST_X + 6, y + TOP + h + 5, w - 12, true);
    }

    private void line(GuiGraphics g, int place, Line line, int x, int y, int w, boolean own) {
        int color = place <= METALS.length ? METALS[place - 1] : own ? PaladiumGui.WHITE : PaladiumGui.SLOT_EDGE;
        g.drawString(font, String.valueOf(place), x + 12 - font.width(String.valueOf(place)), y, color, false);
        int width = font.width(line.value());
        g.drawString(font, font.plainSubstrByWidth(line.name(), w - 26 - width), x + 18, y, own ? PaladiumGui.ORANGE : PaladiumGui.WHITE, false);
        g.drawString(font, line.value(), x + w - width, y, PaladiumGui.MUTED, false);
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        List<Board> boards = boards();
        for (int i = 0; i < boards.size(); i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, x + 22, y + TOP + i * TAB, LEFT, TAB - 3)) continue;
            board = boards.get(i);
            ask(Action.SHOW, "", board.ordinal(), 0);
            return true;
        }
        return false;
    }
}
