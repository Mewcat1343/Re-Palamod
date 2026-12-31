package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.content.hub.Hub.Offer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** What the players sell to each other. The stack in the hand is put on sale from the bottom of the page. */
public class MarketScreen extends HubScreen {
    private static final int ROW_Y = 58, ROW = 23, W = WIDTH - 40;
    private static final String[] ORDERS = {"recent", "cheapest", "name"};
    private Hub.Market market = new Hub.Market(0, 0, 1, false, 0, List.of(), Component.empty());
    private EditBox price;

    public MarketScreen() {
        super(Hub.Page.MARKET);
    }

    static void receive(Hub.Market received) {
        if (!(Minecraft.getInstance().screen instanceof MarketScreen screen)) return;
        screen.market = received;
        if (!received.message().getString().isEmpty()) screen.message = received.message();
    }

    @Override
    protected void init() {
        String typed = price == null ? "" : price.getValue();
        price = new EditBox(font, left() + 142, top() + 177, 70, 14, Component.translatable("screen.repalamod.market.price"));
        price.setMaxLength(10);
        price.setFilter(text -> text.chars().allMatch(Character::isDigit));
        price.setValue(typed);
        price.setHint(Component.translatable("screen.repalamod.market.price"));
        addRenderableWidget(price);
        show(market.page(), market.own(), market.order());
    }

    private void show(int page, boolean own, int order) {
        ask(Action.SHOW, "", page, order + (own ? 10 : 0));
    }

    private long view() {
        return market.order() + (market.own() ? 10 : 0);
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        money(g, market.money(), x, y);
        tab(g, "all", !market.own(), x + 20, y + 38, mouseX, mouseY);
        tab(g, "own", market.own(), x + 92, y + 38, mouseX, mouseY);
        Component order = Component.translatable("screen.repalamod.market." + ORDERS[market.order()]);
        g.drawString(font, order, x + WIDTH - 20 - font.width(order), y + 42, PaladiumGui.inside(mouseX, mouseY, x + 220, y + 38, 90, 15) ? PaladiumGui.WHITE : PaladiumGui.MUTED, false);
        if (market.offers().isEmpty()) PaladiumGui.centeredLabel(g, Component.translatable("screen.repalamod.market.empty"), x + WIDTH / 2.0F, y + 105, PaladiumGui.MUTED);
        ItemStack hovered = ItemStack.EMPTY;
        for (int i = 0; i < market.offers().size(); i++) {
            Offer offer = market.offers().get(i);
            int row = y + ROW_Y + i * ROW;
            g.fill(x + 20, row, x + 20 + W, row + ROW - 2, PaladiumGui.PANEL);
            PaladiumGui.outline(g, x + 20, row, W, ROW - 2, PaladiumGui.EDGE);
            g.renderItem(offer.stack(), x + 24, row + 2);
            g.renderItemDecorations(font, offer.stack(), x + 24, row + 2);
            g.drawString(font, font.plainSubstrByWidth(offer.stack().getHoverName().getString(), 112), x + 46, row + 2, PaladiumGui.WHITE, false);
            g.drawString(font, offer.ended() ? Component.translatable("screen.repalamod.market.ended") : Component.literal(offer.seller()), x + 46, row + 11, offer.ended() ? PaladiumGui.ORANGE : PaladiumGui.MUTED, false);
            Component cost = Economy.text(offer.price());
            g.drawString(font, cost, x + 238 - font.width(cost), row + 7, PaladiumGui.GREEN, false);
            button(g, Component.translatable(offer.own() ? "screen.repalamod.market.take" : "screen.repalamod.shop.buy"), x + 246, row + 3, 60, 15, mouseX, mouseY, offer.own() || offer.price() <= market.money());
            if (PaladiumGui.inside(mouseX, mouseY, x + 22, row, 20, ROW - 2)) hovered = offer.stack();
        }
        ItemStack held = minecraft.player.getMainHandItem();
        PaladiumGui.slot(g, x + 20, y + 175);
        g.renderItem(held, x + 21, y + 176);
        g.renderItemDecorations(font, held, x + 21, y + 176);
        g.drawString(font, held.isEmpty() ? Component.translatable("screen.repalamod.market.hand") : Component.literal(font.plainSubstrByWidth(held.getHoverName().getString(), 94)), x + 43, y + 180, held.isEmpty() ? PaladiumGui.MUTED : PaladiumGui.WHITE, false);
        button(g, Component.translatable("screen.repalamod.shop.sell"), x + 216, y + 176, 46, 16, mouseX, mouseY, !held.isEmpty() && asked() > 0);
        if (market.pages() > 1) {
            Component pages = Component.literal("< " + (market.page() + 1) + "/" + market.pages() + " >");
            g.drawString(font, pages, x + WIDTH - 20 - font.width(pages), y + 180, PaladiumGui.WHITE, false);
        }
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mouseX, mouseY);
    }

    private void tab(GuiGraphics g, String word, boolean chosen, int x, int y, int mouseX, int mouseY) {
        g.fill(x, y, x + 68, y + 15, chosen ? PaladiumGui.RED : PaladiumGui.PANEL);
        PaladiumGui.outline(g, x, y, 68, 15, chosen ? PaladiumGui.RED : PaladiumGui.inside(mouseX, mouseY, x, y, 68, 15) ? PaladiumGui.WHITE : PaladiumGui.EDGE);
        PaladiumGui.centeredLabel(g, Component.translatable("screen.repalamod.market." + word), x + 34, y + 7, PaladiumGui.WHITE);
    }

    private long asked() {
        return price.getValue().isEmpty() ? 0 : Long.parseLong(price.getValue());
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        if (PaladiumGui.inside(mouseX, mouseY, x + 20, y + 38, 68, 15)) show(0, false, market.order());
        else if (PaladiumGui.inside(mouseX, mouseY, x + 92, y + 38, 68, 15)) show(0, true, market.order());
        else if (PaladiumGui.inside(mouseX, mouseY, x + 220, y + 38, 90, 15)) show(0, market.own(), (market.order() + 1) % ORDERS.length);
        else if (PaladiumGui.inside(mouseX, mouseY, x + 216, y + 176, 46, 16) && asked() > 0) {
            ask(Action.LIST, "", asked(), view());
            price.setValue("");
        } else if (market.pages() > 1 && PaladiumGui.inside(mouseX, mouseY, x + 270, y + 174, 45, 18)) {
            show(Math.floorMod(market.page() + (mouseX < x + 290 ? -1 : 1), market.pages()), market.own(), market.order());
        } else {
            for (int i = 0; i < market.offers().size(); i++) {
                if (!PaladiumGui.inside(mouseX, mouseY, x + 246, y + ROW_Y + i * ROW + 3, 60, 15)) continue;
                ask(Action.TAKE, "", market.offers().get(i).id(), view());
                return true;
            }
            return false;
        }
        return true;
    }
}
