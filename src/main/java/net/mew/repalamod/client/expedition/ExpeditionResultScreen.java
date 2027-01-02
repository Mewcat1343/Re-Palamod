package net.mew.repalamod.client.expedition;

import net.mew.repalamod.client.gui.MenuEffects;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.Card;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.Result;
import net.mew.repalamod.content.expedition.Rank;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.mew.repalamod.registry.ModSounds;

/** The rank, then the prizes, turned over one by one with a click. */
public class ExpeditionResultScreen extends Screen implements MenuEffects.Window {
    private static final int CARD_W = 66, CARD_H = 78, GAP = 6;
    private final Result result;
    private final boolean[] shown;
    private int age;
    private float fit = 1.0F;

    public ExpeditionResultScreen(Result result) {
        super(Component.translatable(result.chest() ? "screen.repalamod.expedition.chest" : result.won() ? "screen.repalamod.expedition.won" : "screen.repalamod.expedition.lost"));
        this.result = result;
        this.shown = new boolean[result.cards().size()];
    }

    /** Smaller cards when there are too many of them for the window. */
    @Override
    protected void init() {
        for (fit = 1.0F; fit > 0.3F; fit -= 0.05F) {
            int rows = (result.cards().size() + perRow() - 1) / perRow();
            if (y(0) + rows * (CARD_H + GAP) * fit <= height) return;
        }
    }

    private int perRow() {
        return Math.max(1, Math.min(result.cards().size(), Math.min(10, (int) ((width - 20) / ((CARD_W + GAP) * fit)))));
    }

    private int x(int i) {
        int row = Math.min(perRow(), result.cards().size() - i / perRow() * perRow());
        return Math.round((width - (row * (CARD_W + GAP) - GAP) * fit) / 2 + i % perRow() * (CARD_W + GAP) * fit);
    }

    private int y(int i) {
        return height / 2 - 4 + Math.round(i / perRow() * (CARD_H + GAP) * fit);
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
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.LOOT_FLIP.get(), 1.0F));
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(switch (result.cards().get(i).rarity()) {
            case COMMON -> ModSounds.LOOT_COMMON.get();
            case RARE -> ModSounds.LOOT_RARE.get();
            case EPIC -> ModSounds.LOOT_EPIC.get();
            case LEGENDARY -> ModSounds.LOOT_LEGENDARY.get();
        }, 1.0F));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        MenuEffects.background(this, g);
        int top = result.chest() ? height / 2 - 36 : height / 2 - 112;
        PaladiumGui.title(g, title, (width - Math.min(width - 20, PaladiumGui.titleWidth(title))) / 2.0F, top, width - 20);
        if (result.chest()) {
            PaladiumGui.centeredLabel(g, Component.translatable("screen.repalamod.expedition.bagged"), width / 2.0F, top + 20, PaladiumGui.MUTED);
        } else if (result.won()) {
            // the medal falls into place
            float drop = Math.max(0.0F, 1.0F - (age + partialTick) / 8.0F);
            int size = Math.round(64 * (1.0F + 1.5F * drop));
            ExpeditionClient.sprite(g, "rank_" + Rank.values()[result.rank()].id(), width / 2 - size / 2, top + 52 - size / 2, size, size);
        } else {
            ExpeditionClient.sprite(g, "fail", width / 2 - 24, top + 28, 48, 48);
        }
        if (!result.chest()) PaladiumGui.centeredLabel(g, Component.translatable("screen.repalamod.expedition.score", ExpeditionClient.time(result.seconds()), result.score()), width / 2.0F, top + 90, PaladiumGui.WHITE);
        if (!result.won()) PaladiumGui.centeredLabel(g, Component.translatable("screen.repalamod.expedition.again"), width / 2.0F, height / 2.0F + 6, PaladiumGui.MUTED);
        for (int i = 0; i < result.cards().size(); i++) {
            Card card = result.cards().get(i);
            g.pose().pushPose();
            g.pose().translate(x(i), y(i), 0);
            g.pose().scale(fit, fit, 1.0F);
            card(g, card, shown[i], over(mouseX, mouseY, i));
            g.pose().popPose();
        }
        super.render(g, mouseX, mouseY, partialTick);
        for (int i = 0; i < shown.length; i++) if (shown[i] && over(mouseX, mouseY, i)) g.renderTooltip(font, result.cards().get(i).stack(), mouseX, mouseY);
    }

    private void card(GuiGraphics g, Card card, boolean shown, boolean over) {
        if (!shown) {
            ExpeditionClient.sprite(g, "card_back", 0, over ? -3 : 0, CARD_W, CARD_H);
            return;
        }
        ExpeditionClient.sprite(g, "card_" + card.rarity().id(), 0, 0, CARD_W, CARD_H);
        ExpeditionCardsScreen.item(g, card.stack(), CARD_W / 2, CARD_H * 41 / 100, 1.6F);
        String count = "x" + card.stack().getCount();
        g.fill(CARD_W / 2 - 12, 53, CARD_W / 2 + 12, 64, card.rarity().color);
        g.drawString(font, count, (CARD_W - font.width(count)) / 2, 55, PaladiumGui.WHITE, false);
    }

    private boolean over(double mouseX, double mouseY, int i) {
        return PaladiumGui.inside(mouseX, mouseY, x(i), y(i), Math.round(CARD_W * fit), Math.round(CARD_H * fit));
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
