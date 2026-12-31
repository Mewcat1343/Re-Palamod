package net.mew.repalamod.client.golem;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.golem.GolemChoice;
import net.mew.repalamod.content.golem.GolemEntity;
import net.mew.repalamod.content.golem.GolemMetal;
import net.mew.repalamod.content.golem.Golems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.List;
import java.util.stream.Stream;

/** What the owner decides about some of the skills, one tab for each. */
public class GolemChoiceScreen extends GolemWindow {
    private static final int H = 220, TAB_X = 359, TAB_Y = 47, TAB_W = 59, TAB_H = 19, TAB_STEP = 23;
    /** Corner and size of the cards, for two, three and four answers. */
    private static final int[][][] CARDS = {
            {{89, 84, 92, 105}, {218, 84, 92, 105}}, {{69, 84, 88, 104}, {161, 84, 72, 104}, {237, 84, 88, 104}},
            {{95, 70, 92, 56}, {218, 70, 92, 56}, {95, 129, 92, 56}, {218, 129, 92, 56}}};
    private GolemChoice open;

    public GolemChoiceScreen(GolemEntity golem) {
        super(golem, "golem.repalamod.choices", H, 197);
    }

    private List<GolemChoice> known() {
        return Stream.of(GolemChoice.VALUES).filter(choice -> golem.sheet().has(choice.skill)).toList();
    }

    @Nullable
    private GolemChoice open() {
        List<GolemChoice> known = known();
        if (!known.contains(open)) open = known.isEmpty() ? null : known.get(0);
        return open;
    }

    /** A metal has to be learnt before it is asked for. */
    private boolean may(GolemChoice choice, int answer) {
        return choice != GolemChoice.METAL || golem.sheet().has(GolemMetal.VALUES[answer - 1].skill);
    }

    private int chosen(GolemChoice choice) {
        return choice == GolemChoice.METAL ? golem.sheet().metal().ordinal() + 1 : golem.sheet().choice(choice);
    }

    @Override
    protected void frame(GuiGraphics g, int x, int y) {
        GolemChoice choice = open();
        GolemArt.sprite(g, "choice/" + (choice == null ? 2 : choice.answers), x, y, W, H);
        title(g, x, y);
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        GolemChoice choice = open();
        if (back(g, x, y, mouseX, mouseY)) g.renderTooltip(font, Component.translatable("golem.repalamod.nav.back"), mouseX, mouseY);
        if (choice == null) {
            PaladiumGui.centeredLabel(g, Component.translatable("golem.repalamod.choices.none"), x + 197, y + 122, PaladiumGui.WHITE);
            return;
        }
        List<GolemChoice> known = known();
        for (int i = 0; i < known.size(); i++) {
            int top = y + TAB_Y + i * TAB_STEP;
            GolemArt.sprite(g, "choice/tab" + (known.get(i) == choice || PaladiumGui.inside(mouseX, mouseY, x + TAB_X, top, TAB_W, TAB_H) ? "_hover" : ""), x + TAB_X, top, TAB_W, TAB_H);
            Component name = known.get(i).title();
            float w = Math.min(TAB_W - 10, PaladiumGui.labelWidth(name));
            PaladiumWidgets.fitted(g, name, x + TAB_X + (TAB_W - w) / 2, top + 7, TAB_W - 10, PaladiumGui.WHITE);
        }
        PaladiumGui.centeredLabel(g, choice.title(), x + 197, y + 58, GolemArt.PALE);
        int now = chosen(choice);
        for (int i = 1; i <= choice.answers; i++) {
            int[] card = CARDS[choice.answers - 2][i - 1];
            int left = x + card[0], top = y + card[1], w = card[2], h = card[3];
            boolean may = may(choice, i), over = may && PaladiumGui.inside(mouseX, mouseY, left, top, w, h);
            if (!may) g.setColor(0.4F, 0.4F, 0.4F, 1);
            GolemArt.sprite(g, "choice/" + choice.answers + "_" + i + (over || now == i ? "_hover" : ""), left, top, w, h);
            g.setColor(1, 1, 1, 1);
            Component text = choice.answer(i);
            float scale = 0.75F;
            int room = w - 20, lines = Math.min(font.split(text, Math.round(room / scale)).size(), (int) ((h - 14) / (10 * scale)));
            PaladiumWidgets.smallLines(g, text, left + 10, top + (h - lines * 10 * scale) / 2, room, scale, lines, over || now == i ? 0xFF1E1408 : may ? PaladiumGui.WHITE : PaladiumGui.MUTED);
        }
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        List<GolemChoice> known = known();
        for (int i = 0; i < known.size(); i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, x + TAB_X, y + TAB_Y + i * TAB_STEP, TAB_W, TAB_H)) continue;
            open = known.get(i);
            return true;
        }
        GolemChoice choice = open();
        if (choice != null) {
            for (int i = 1; i <= choice.answers; i++) {
                int[] card = CARDS[choice.answers - 2][i - 1];
                if (!may(choice, i) || !PaladiumGui.inside(mouseX, mouseY, x + card[0], y + card[1], card[2], card[3])) continue;
                GolemArt.ask(Golems.Action.CHOOSE, golem.getId(), choice.ordinal(), i);
                return true;
            }
        }
        return super.press(x, y, mouseX, mouseY);
    }
}
