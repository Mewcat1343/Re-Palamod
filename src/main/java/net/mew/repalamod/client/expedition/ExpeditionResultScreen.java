package net.mew.repalamod.client.expedition;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.Card;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.Result;
import net.mew.repalamod.content.expedition.Rank;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** The rank, then the prizes, turned over one by one with a click. */
public class ExpeditionResultScreen extends Screen {
    private static final int CARD_W = 66, CARD_H = 78, GAP = 6;
    private final Result result;
    private final boolean[] shown;
    private int age;

    public ExpeditionResultScreen(Result result) {
        super(Component.translatable(result.won() ? "screen.repalamod.expedition.won" : "screen.repalamod.expedition.lost"));
        this.result = result;
        this.shown = new boolean[result.cards().size()];
    }

    private int perRow() {
        return Math.max(1, Math.min(result.cards().size(), Math.min(7, (width - 20) / (CARD_W + GAP))));
    }

    private int x(int i) {
        int row = Math.min(perRow(), result.cards().size() - i / perRow() * perRow());
        return (width - row * (CARD_W + GAP) + GAP) / 2 + i % perRow() * (CARD_W + GAP);
    }

    private int y(int i) {
        return height / 2 - 4 + i / perRow() * (CARD_H + GAP);
    }

    @Override
    public void tick() {
        age++;
        // whoever does not click sees them all the same
        if (age > 60 && age % 10 == 0) for (int i = 0; i < shown.length; i++) {
            if (shown[i]) continue;
            turn(i);
            break;
        }
    }

    private void turn(int i) {
        shown[i] = true;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8F + 0.2F * result.cards().get(i).rarity().ordinal()));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int top = height / 2 - 112;
        PaladiumGui.title(g, title, (width - Math.min(width - 20, PaladiumGui.titleWidth(title))) / 2.0F, top, width - 20);
        if (result.won()) {
            // the medal falls into place
            float drop = Math.max(0.0F, 1.0F - (age + partialTick) / 8.0F);
            int size = Math.round(64 * (1.0F + 1.5F * drop));
            ExpeditionClient.sprite(g, "rank_" + Rank.values()[result.rank()].id(), width / 2 - size / 2, top + 52 - size / 2, size, size);
        } else {
            ExpeditionClient.sprite(g, "fail", width / 2 - 24, top + 28, 48, 48);
        }
        PaladiumGui.centeredLabel(g, Component.translatable("screen.repalamod.expedition.score", ExpeditionClient.time(result.seconds()), result.score()), width / 2.0F, top + 90, PaladiumGui.WHITE);
        if (!result.won()) PaladiumGui.centeredLabel(g, Component.translatable("screen.repalamod.expedition.again"), width / 2.0F, height / 2.0F + 6, PaladiumGui.MUTED);
        for (int i = 0; i < result.cards().size(); i++) {
            Card card = result.cards().get(i);
            int x = x(i), y = y(i);
            if (!shown[i]) {
                ExpeditionClient.sprite(g, "card_back", x, y - (over(mouseX, mouseY, i) ? 3 : 0), CARD_W, CARD_H);
                continue;
            }
            ExpeditionClient.sprite(g, "card_" + card.rarity().id(), x, y, CARD_W, CARD_H);
            ExpeditionCardsScreen.item(g, card.stack(), x + CARD_W / 2, y + CARD_H * 41 / 100, 1.6F);
            String count = "x" + card.stack().getCount();
            g.fill(x + CARD_W / 2 - 12, y + 53, x + CARD_W / 2 + 12, y + 64, card.rarity().color);
            g.drawString(font, count, x + (CARD_W - font.width(count)) / 2, y + 55, PaladiumGui.WHITE, false);
        }
        super.render(g, mouseX, mouseY, partialTick);
        for (int i = 0; i < shown.length; i++) if (shown[i] && over(mouseX, mouseY, i)) g.renderTooltip(font, result.cards().get(i).stack(), mouseX, mouseY);
    }

    private boolean over(double mouseX, double mouseY, int i) {
        return PaladiumGui.inside(mouseX, mouseY, x(i), y(i), CARD_W, CARD_H);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < shown.length; i++) {
            if (shown[i] || !over(mouseX, mouseY, i)) continue;
            turn(i);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
