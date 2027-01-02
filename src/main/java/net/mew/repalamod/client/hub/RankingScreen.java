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
import net.minecraft.util.Mth;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** The boards as on Paladium: one's own place and the list of the boards in a bar, then the best ones in large rows. */
public class RankingScreen extends HubScreen {
    private static final int W = 420, H = 236, LEFT = 16, WIDE = 381, BAR_Y = 36, BAR_H = 21, LIST_Y = 66, ROW = 20, LIST_H = 156, PLACE_X = 236, PLACE_W = 46, PICK_X = 288, PICK_W = 105, CHOICE = 15;
    private static final int[] METALS = {0xFFFFC83D, 0xFFC9CED6, 0xFFCD7F42};
    private static final int LINE = 0xFF2C2B32, BLACK = 0xFF0C0B0E;
    private static Board board = Board.JOBS;
    private static boolean opened;
    private static Ranking.View view = new Ranking.View(0, List.of(), 0, Component.empty());
    private boolean choosing, dragged;
    private float scroll, goal, unrolled;
    private long frame = System.currentTimeMillis();

    public RankingScreen() {
        super(Hub.Page.RANKING, W, H);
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

    private static String icon(Board board) {
        return switch (board) {
            case JOBS -> "job/icon_miner";
            case MONEY, BOUNTIES -> "ranking/money";
            case KILLS -> "ranking/boss";
            case QUESTS -> "ranking/end";
            case FACTIONS -> "ranking/koth";
            case TRIXIUM -> "trixium/trixium";
        };
    }

    @Override
    protected void init() {
        if (!opened || !boards().contains(board)) board = boards().get(0);
        opened = true;
        ask(Action.SHOW, "", board.ordinal(), 0);
    }

    @Override
    protected void frame(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + W, y + H, 0xFF19181D);
        g.fill(x + 11, y + 3, x + W - 11, y + 4, LINE);
        g.fill(x + 11, y + H - 4, x + W - 11, y + H - 3, LINE);
        g.fill(x + 3, y + 11, x + 4, y + H - 11, LINE);
        g.fill(x + W - 4, y + 11, x + W - 3, y + H - 11, LINE);
        // a red stair in each corner
        for (int i = 0; i < 3; i++) for (int side = 0; side < 4; side++) {
            int left = side % 2 == 0 ? x + 3 + i * 2 : x + W - 5 - i * 2, top = side < 2 ? y + 7 - i * 2 : y + H - 9 + i * 2;
            g.fill(left, top, left + 2, top + 2, PaladiumGui.RED);
        }
        PaladiumGui.title(g, title, x + LEFT, y + 14, 220);
    }

    @Override
    protected int closeX() {
        return W - 21;
    }

    @Override
    protected int closeY() {
        return 12;
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        long now = System.currentTimeMillis();
        float step = 1 - (float) Math.exp((frame - now) / 60.0);
        frame = now;
        scroll = Math.abs(goal - scroll) < 0.3F ? goal : Mth.lerp(step, scroll, goal);
        unrolled = Mth.lerp(step, unrolled, choosing ? 1 : 0);
        boolean here = view.board() == board.ordinal();

        int left = x + LEFT, bar = y + BAR_Y;
        PaladiumGui.outline(g, left, bar, WIDE, BAR_H, LINE);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.ranking.place"), left + 10, bar + 8, PaladiumGui.WHITE);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.ranking.player"), left + 47, bar + 8, PaladiumGui.WHITE);
        Component own = Component.translatable("screen.repalamod.ranking.own");
        PaladiumGui.label(g, own, x + PLACE_X - 7 - PaladiumGui.labelWidth(own), bar + 8, PaladiumGui.WHITE);
        g.fill(x + PLACE_X, bar + 2, x + PLACE_X + PLACE_W, bar + BAR_H - 2, 0xFF000000);
        big(g, Component.literal(here && view.own() > 0 ? String.valueOf(view.own()) : "-"), x + PLACE_X + PLACE_W / 2.0F, bar + 5, 0.7F, PLACE_W - 6, PaladiumGui.WHITE, 0.5F);
        boolean overPick = PaladiumGui.inside(mouseX, mouseY, x + PICK_X, bar + 2, PICK_W, BAR_H - 4);
        g.fill(x + PICK_X, bar + 2, x + PICK_X + PICK_W, bar + BAR_H - 2, overPick ? 0xFF111014 : 0xFF000000);
        choice(g, board, x + PICK_X, bar + 3, PaladiumGui.WHITE);
        for (int i = 0; i < 3; i++) g.fill(x + PICK_X + PICK_W - 12 + i, bar + (choosing ? 12 - i : 9 + i), x + PICK_X + PICK_W - 6 - i, bar + (choosing ? 13 - i : 10 + i), PaladiumGui.WHITE);

        List<Line> lines = here ? view.lines() : List.of();
        int overY = unrolled > 0.05F && PaladiumGui.inside(mouseX, mouseY, x + PICK_X, bar, PICK_W, 200) ? -1 : mouseY;
        PaladiumGui.clip(g, left, y + LIST_Y, WIDE, LIST_H);
        for (int i = (int) scroll / ROW; i < lines.size() && i * ROW - scroll < LIST_H; i++) {
            int row = Math.round(y + LIST_Y + i * ROW - scroll);
            line(g, i + 1, lines.get(i), left, row, i + 1 == view.own(), PaladiumGui.inside(mouseX, overY, left, row, WIDE, ROW - 1));
        }
        g.disableScissor();
        if (here && lines.isEmpty()) PaladiumGui.centeredLabel(g, Component.translatable("ranking.repalamod.nobody"), x + W / 2.0F, y + LIST_Y + LIST_H / 2.0F - 3, PaladiumGui.MUTED);
        int length = lines.size() * ROW;
        if (length > LIST_H) {
            int thumb = thumb(length), top = Math.round((LIST_H - thumb) * scroll / (length - LIST_H));
            g.fill(x + W - 14, y + LIST_Y, x + W - 12, y + LIST_Y + LIST_H, 0xFF413736);
            g.fill(x + W - 15, y + LIST_Y + top, x + W - 11, y + LIST_Y + top + thumb, 0xFF9E9E9E);
        }
        if (unrolled > 0.02F) choices(g, x + PICK_X, bar + BAR_H - 2, mouseX, mouseY);
    }

    /** {@code align}: 0 from {@code x} on, 0.5 around it, 1 before it. */
    private static void big(GuiGraphics g, Component text, float x, float y, float scale, int most, int color, float align) {
        scale = Math.min(scale, most / (float) Math.max(1, PaladiumGui.titleWidth(text)));
        g.pose().pushPose();
        g.pose().translate(x - PaladiumGui.titleWidth(text) * scale * align, y + 1.5F + 15 * (0.7F - scale) / 2, 0);
        g.pose().scale(scale, scale, 1);
        PaladiumGui.title(g, text, 0, 0, 1000, color, 0xFF3A3A42);
        g.pose().popPose();
    }

    private static void choice(GuiGraphics g, Board board, int x, int y, int color) {
        PaladiumGui.sprite(g, icon(board), x + 5, y + 3, 9, 9);
        Component name = name(board);
        float width = Math.min(PICK_W - 36, PaladiumGui.labelWidth(name));
        PaladiumWidgets.fitted(g, name, x + PICK_W - 17 - width, y + 5, PICK_W - 36, color);
    }

    private void choices(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        List<Board> boards = boards();
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        PaladiumGui.clip(g, x, y, PICK_W, boards.size() * CHOICE * unrolled + 1);
        g.fill(x, y, x + PICK_W, y + boards.size() * CHOICE + 1, 0xFF2C2B32);
        for (int i = 0; i < boards.size(); i++) {
            int row = y + i * CHOICE;
            boolean over = PaladiumGui.inside(mouseX, mouseY, x, row, PICK_W, CHOICE);
            g.fill(x + 1, row, x + PICK_W - 1, row + CHOICE - 1, boards.get(i) == board ? 0xFF92130C : over ? 0xFF222127 : 0xFF000000);
            choice(g, boards.get(i), x, row, boards.get(i) == board || over ? PaladiumGui.WHITE : 0xFFC8C8D0);
        }
        g.disableScissor();
        g.pose().popPose();
    }

    private void line(GuiGraphics g, int place, Line line, int x, int y, boolean own, boolean over) {
        g.fill(x, y, x + WIDE, y + ROW - 1, over ? 0xFF1B1A20 : BLACK);
        if (own) g.fill(x, y, x + 2, y + ROW - 1, PaladiumGui.RED);
        int color = place <= METALS.length ? METALS[place - 1] : PaladiumGui.WHITE;
        big(g, Component.literal(String.valueOf(place)), x + 21, y + 4, 0.65F, 30, color, 0.5F);
        Heads.draw(g, line.head(), x + 51, y + 4, 11);
        PaladiumWidgets.small(g, Component.literal(line.name()), x + 72, y + (line.under().isEmpty() ? 6.5F : 3.5F), 0.8F, own ? PaladiumGui.ORANGE : PaladiumGui.WHITE);
        if (!line.under().isEmpty()) PaladiumWidgets.small(g, Component.literal(line.under()), x + 72, y + 11.5F, 0.65F, PaladiumGui.MUTED);
        big(g, line.value(), x + WIDE - 13, y + 4, 0.65F, 170, color, 1);
    }

    private static int thumb(int length) {
        return Math.max(14, LIST_H * LIST_H / length);
    }

    private float limit(float wanted) {
        return Mth.clamp(wanted, 0, Math.max(0, view.lines().size() * ROW - LIST_H));
    }

    private void drag(int y, double mouseY) {
        int length = view.lines().size() * ROW;
        if (length > LIST_H) goal = limit((float) ((mouseY - y - LIST_Y - thumb(length) / 2.0) / (LIST_H - thumb(length)) * (length - LIST_H)));
    }

    @Override
    protected void wheel(double mouseX, double mouseY, int way) {
        goal = limit(goal + way * 2 * ROW);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!dragged) return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        drag(top(), mouseY / fit());
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragged = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /** For the photos of the interface. */
    public void openChoices() {
        choosing = true;
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        if (choosing) {
            choosing = false;
            List<Board> boards = boards();
            for (int i = 0; i < boards.size(); i++) {
                if (!PaladiumGui.inside(mouseX, mouseY, x + PICK_X, y + BAR_Y + BAR_H - 2 + i * CHOICE, PICK_W, CHOICE)) continue;
                board = boards.get(i);
                goal = scroll = 0;
                ask(Action.SHOW, "", board.ordinal(), 0);
            }
            return true;
        }
        if (PaladiumGui.inside(mouseX, mouseY, x + PICK_X, y + BAR_Y, PICK_W, BAR_H)) return choosing = true;
        if (!PaladiumGui.inside(mouseX, mouseY, x + W - 17, y + LIST_Y, 8, LIST_H)) return false;
        dragged = true;
        drag(y, mouseY);
        return true;
    }
}
