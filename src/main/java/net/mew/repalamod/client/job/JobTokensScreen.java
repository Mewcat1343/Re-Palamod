package net.mew.repalamod.client.job;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.client.hub.HubScreen;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.expedition.Rarity;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.content.hub.Hub.Page;
import net.mew.repalamod.content.job.JobTokens;
import net.mew.repalamod.content.job.JobTokens.Card;
import net.mew.repalamod.content.job.JobTokens.Token;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** The tokens won with the levels, and the cards of the chosen one: one click takes a card, and the others are gone. */
public class JobTokensScreen extends HubScreen {
    private static final int W = 420, H = 236, SIDE = 8, CARD_W = 92, CARD_H = 109, CARD_Y = 86, GAP = 16, TOKEN_Y = 47, TOKEN = 24, SHOWN = 12, TURN_MS = 320;
    private int chosen;
    private int shownSeed;
    private long shownAt;

    public JobTokensScreen() {
        super(Page.JOBS, W, H);
    }

    @Override
    protected boolean isInner() {
        return true;
    }

    @Override
    protected Screen before() {
        return new JobsScreen();
    }

    @Override
    protected int closeX() {
        return W - SIDE - 27;
    }

    @Override
    protected void frame(GuiGraphics g, int x, int y) {
        PaladiumGui.frame(g, x + SIDE, y, W - 2 * SIDE, H);
        PaladiumGui.title(g, Component.translatable("screen.repalamod.jobs.tokens"), x + SIDE + 30, y + 21, 260);
    }

    /** The newest last, as they came. */
    private static List<Token> tokens() {
        List<Token> all = JobsClient.tokens();
        return all.size() <= SHOWN ? all : all.subList(0, SHOWN);
    }

    private static List<Card> cards(Token token) {
        return Stream.of(Card.values()).filter(token::has).toList();
    }

    private static int cardX(int x, int i, int count) {
        return x + (W - count * CARD_W - (count - 1) * GAP) / 2 + i * (CARD_W + GAP);
    }

    private static int tokenX(int x, int i, int count) {
        return x + (W - count * (TOKEN + 4) + 4) / 2 + i * (TOKEN + 4);
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        List<Token> tokens = tokens();
        if (tokens.isEmpty()) {
            PaladiumGui.sprite(g, "job/token", x + W / 2 - 24, y + 78, 48, 56);
            int line = y + 146;
            for (var part : font.split(Component.translatable("screen.repalamod.jobs.tokens.none"), 260)) {
                g.drawCenteredString(font, part, x + W / 2, line, 0xFFC8C8D0);
                line += 11;
            }
            return;
        }
        chosen = Math.min(chosen, tokens.size() - 1);
        for (int i = 0; i < tokens.size(); i++) {
            Token token = tokens.get(i);
            int left = tokenX(x, i, tokens.size());
            boolean over = PaladiumGui.inside(mouseX, mouseY, left, y + TOKEN_Y, TOKEN, TOKEN + 4);
            if (i == chosen || over) PaladiumGui.tinted(g, "lucky/hexagon", left - 2, y + TOKEN_Y - 2, TOKEN + 4, TOKEN + 8, i == chosen ? PaladiumGui.WHITE : 0xFF6A6A76);
            PaladiumGui.sprite(g, "job/token_" + token.job().id(), left, y + TOKEN_Y, TOKEN, TOKEN + 4);
        }
        Token token = tokens.get(chosen);
        long now = System.currentTimeMillis();
        if (token.seed() != shownSeed) {
            shownSeed = token.seed();
            shownAt = now;
        }
        Component of = Component.translatable("job.repalamod." + token.job().id()).append("  ").append(Component.translatable("screen.repalamod.jobs.level", token.level()));
        PaladiumGui.centeredLabel(g, of, x + W / 2.0F, y + CARD_Y - 10, token.job().color);

        List<Card> cards = cards(token);
        ItemStack hovered = ItemStack.EMPTY;
        for (int i = 0; i < cards.size(); i++) {
            // the cards turn over one after the other
            float turned = Mth.clamp((now - shownAt - i * 90) / (float) TURN_MS, 0, 1), side = Math.abs(Mth.cos(turned * Mth.PI));
            int left = cardX(x, i, cards.size());
            boolean over = turned == 1 && PaladiumGui.inside(mouseX, mouseY, left, y + CARD_Y, CARD_W, CARD_H);
            g.pose().pushPose();
            g.pose().translate(left + CARD_W / 2.0F, y + CARD_Y + (over ? -4 : 0), 0);
            g.pose().scale(Math.max(0.02F, side), 1, 1);
            if (turned < 0.5F) PaladiumGui.sprite(g, "expedition/card_back", -CARD_W / 2, 0, CARD_W, CARD_H);
            else card(g, token, cards.get(i));
            g.pose().popPose();
            if (over && cards.get(i) == Card.ITEM) hovered = token.item();
        }
        PaladiumGui.centeredLabel(g, Component.translatable("screen.repalamod.jobs.tokens.pick"), x + W / 2.0F, y + 207, PaladiumGui.WHITE);
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mouseX, mouseY);
    }

    /** Around the middle of its upper edge. */
    private void card(GuiGraphics g, Token token, Card card) {
        Rarity rarity = token.rarity();
        PaladiumGui.sprite(g, "expedition/card_" + rarity.id(), -CARD_W / 2, 0, CARD_W, CARD_H);
        Component name = Component.translatable("screen.repalamod.jobs.card." + card.name().toLowerCase(Locale.ROOT));
        float half = PaladiumGui.labelWidth(name) / 2.0F + 5;
        int middle = Math.round(CARD_H * 0.755F);
        g.fill(Math.round(-half), middle - 6, Math.round(half), middle + 5, rarity.color);
        PaladiumGui.centeredLabel(g, name, 0, middle - 2.5F, PaladiumGui.WHITE);
        int centerY = CARD_H * 41 / 100;
        Component text = switch (card) {
            case MONEY -> {
                PaladiumGui.sprite(g, "ranking/money", -17, centerY - 17, 34, 34);
                yield Economy.text(token.money());
            }
            case EXPERIENCE -> {
                PaladiumGui.sprite(g, "job/icon_" + token.job().id(), -16, centerY - 16, 32, 32);
                yield Component.literal("+" + token.experience() + " XP");
            }
            case ITEM -> {
                ItemStack item = token.item();
                g.pose().pushPose();
                g.pose().translate(-16, centerY - 16, 0);
                g.pose().scale(2, 2, 0.5F);
                g.renderItem(item, 0, 0);
                g.pose().popPose();
                yield Component.literal(item.getCount() + " ").append(item.getHoverName());
            }
        };
        float scale = Math.min(0.8F, (CARD_W - 16.0F) / font.width(text));
        PaladiumWidgets.small(g, text, -font.width(text) * scale / 2, middle + 9, scale, PaladiumGui.WHITE);
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        List<Token> tokens = tokens();
        for (int i = 0; i < tokens.size(); i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, tokenX(x, i, tokens.size()), y + TOKEN_Y, TOKEN, TOKEN + 4)) continue;
            chosen = i;
            return true;
        }
        if (chosen >= tokens.size()) return false;
        Token token = tokens.get(chosen);
        List<Card> cards = cards(token);
        for (int i = 0; i < cards.size(); i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, cardX(x, i, cards.size()), y + CARD_Y, CARD_W, CARD_H)) continue;
            if (token.seed() != shownSeed || System.currentTimeMillis() - shownAt < TURN_MS + i * 90L) return false;
            ask(Action.TAKE, "", token.seed(), cards.get(i).ordinal());
            return true;
        }
        return false;
    }
}
