package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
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

/** The stall of the market, green: what the players sell under one tab, one's own sales under the other. */
public class MarketScreen extends HubScreen {
    private static final int BOX_X = 14, BOX_Y = 60, BOX_W = 302, BOX_H = 138, ROW_Y = BOX_Y + 17, ROW = 20, TAB_W = 52;
    private static final String[] ORDERS = {"recent", "cheapest", "name"};
    private Hub.Market market = new Hub.Market(0, 0, 1, false, 0, List.of(), Component.empty());
    private EditBox price;

    public MarketScreen() {
        super(Hub.Page.MARKET);
    }

    static void receive(Hub.Market received) {
        if (!(Minecraft.getInstance().screen instanceof MarketScreen screen)) return;
        screen.market = received;
        screen.price.visible = received.own();
        if (!received.message().getString().isEmpty()) screen.message = received.message();
    }

    @Override
    protected void init() {
        String typed = price == null ? "" : price.getValue();
        price = new EditBox(font, left() + 178, top() + BOX_Y + BOX_H - 18, 70, 13, Component.translatable("screen.repalamod.market.price"));
        price.setMaxLength(10);
        price.setFilter(text -> text.chars().allMatch(Character::isDigit));
        price.setValue(typed);
        price.setHint(Component.translatable("screen.repalamod.market.price"));
        price.visible = market.own();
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
    protected void frame(GuiGraphics g, int x, int y) {
        PaladiumGui.frame(g, x, y, windowWidth, windowHeight);
        PaladiumGui.sprite(g, "menu/awning_green", x + 12, y - 6, windowWidth - 24, 24);
        PaladiumGui.centeredTitle(g, title, x + windowWidth / 2.0F, y + 23, 160, 0xFF5AD401, 0xFF00882E);
    }

    @Override
    protected int closeY() {
        return 25;
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        PaladiumWidgets.tab(g, Component.translatable("screen.repalamod.shop.buy"), x + BOX_X, y + BOX_Y - 16, TAB_W, 16, !market.own(), mouseX, mouseY);
        PaladiumWidgets.tab(g, Component.translatable("screen.repalamod.shop.sell"), x + BOX_X + TAB_W + 2, y + BOX_Y - 16, TAB_W, 16, market.own(), mouseX, mouseY);
        PaladiumWidgets.money(g, Economy.text(market.money()), x + BOX_X + BOX_W - 84, y + BOX_Y - 17, 84, 14);
        g.fill(x + BOX_X, y + BOX_Y, x + BOX_X + BOX_W, y + BOX_Y + BOX_H, PaladiumGui.PANEL);
        Component order = Component.translatable("screen.repalamod.market." + ORDERS[market.order()]);
        PaladiumWidgets.row(g, x + BOX_X + BOX_W - 104, y + BOX_Y + 3, 100, 12, overOrder(x, y, mouseX, mouseY));
        PaladiumWidgets.small(g, order, x + BOX_X + BOX_W - 54 - font.width(order) * 0.375F, y + BOX_Y + 6, 0.75F, PaladiumGui.WHITE);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.market." + (market.own() ? "own" : "all")), x + BOX_X + 6, y + BOX_Y + 7, PaladiumGui.WHITE);
        if (market.offers().isEmpty()) PaladiumGui.centeredLabel(g, Component.translatable("screen.repalamod.market.empty"), x + windowWidth / 2.0F, y + BOX_Y + 62, PaladiumGui.MUTED);
        ItemStack hovered = ItemStack.EMPTY;
        for (int i = 0; i < market.offers().size(); i++) {
            Offer offer = market.offers().get(i);
            int row = y + ROW_Y + i * ROW, left = x + BOX_X + 4;
            g.fill(left, row, x + BOX_X + BOX_W - 4, row + ROW - 2, 0xFF111015);
            PaladiumGui.sprite(g, "menu/frame_grey", left, row - 1, 20, 20);
            g.renderItem(offer.stack(), left + 2, row + 1);
            g.renderItemDecorations(font, offer.stack(), left + 2, row + 1);
            g.drawString(font, font.plainSubstrByWidth(offer.stack().getHoverName().getString(), 138), left + 25, row + 1, PaladiumGui.WHITE, false);
            PaladiumWidgets.small(g, offer.ended() ? Component.translatable("screen.repalamod.market.ended") : Component.literal(offer.seller()), left + 25, row + 11, 0.7F, offer.ended() ? PaladiumGui.ORANGE : PaladiumGui.MUTED);
            boolean possible = offer.own() || offer.price() <= market.money(), over = possible && overOffer(x, y, i, mouseX, mouseY);
            int buttonX = x + BOX_X + BOX_W - 118;
            PaladiumWidgets.row(g, buttonX, row + 2, 56, 14, false);
            PaladiumGui.sprite(g, "menu/dollar", buttonX + 4, row + 6, 11, 6);
            PaladiumWidgets.fitted(g, Economy.text(offer.price()), buttonX + 18, row + 7, 36, possible ? PaladiumGui.WHITE : PaladiumGui.MUTED);
            PaladiumWidgets.button(g, Component.translatable(offer.own() ? "screen.repalamod.market.take" : "screen.repalamod.shop.buy"), buttonX + 59, row + 2, 52, 14, over ? mouseX : -1, mouseY, possible, offer.own() ? PaladiumWidgets.Look.RED : PaladiumWidgets.Look.GREEN);
            if (PaladiumGui.inside(mouseX, mouseY, left, row, 20, ROW - 2)) hovered = offer.stack();
        }
        int bottom = y + BOX_Y + BOX_H - 19;
        if (market.own()) {
            ItemStack held = minecraft.player.getMainHandItem();
            PaladiumGui.slot(g, x + BOX_X + 4, bottom);
            g.renderItem(held, x + BOX_X + 5, bottom + 1);
            g.renderItemDecorations(font, held, x + BOX_X + 5, bottom + 1);
            g.drawString(font, held.isEmpty() ? Component.translatable("screen.repalamod.market.hand") : Component.literal(font.plainSubstrByWidth(held.getHoverName().getString(), 132)), x + BOX_X + 27, bottom + 5, held.isEmpty() ? PaladiumGui.MUTED : PaladiumGui.WHITE, false);
            PaladiumWidgets.button(g, Component.translatable("screen.repalamod.shop.sell"), x + BOX_X + BOX_W - 62, bottom + 1, 56, 15, mouseX, mouseY, !held.isEmpty() && asked() > 0, PaladiumWidgets.Look.GREEN);
        } else if (market.pages() > 1) {
            int middle = x + windowWidth / 2;
            PaladiumWidgets.iconButton(g, "menu/left", middle - 34, bottom + 2, 13, 13, 4, mouseX, mouseY, true);
            PaladiumWidgets.plate(g, middle - 19, bottom + 2, 38, 13, PaladiumWidgets.Look.GRAY, false, true);
            PaladiumGui.centeredLabel(g, Component.literal((market.page() + 1) + "/" + market.pages()), middle, bottom + 6, PaladiumGui.WHITE);
            PaladiumWidgets.iconButton(g, "menu/right", middle + 21, bottom + 2, 13, 13, 4, mouseX, mouseY, true);
        }
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mouseX, mouseY);
    }

    private static boolean overOffer(int x, int y, int i, double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, x + BOX_X + BOX_W - 59, y + ROW_Y + i * ROW + 2, 52, 14);
    }

    private static boolean overOrder(int x, int y, double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, x + BOX_X + BOX_W - 104, y + BOX_Y + 3, 100, 12);
    }

    private long asked() {
        return price.getValue().isEmpty() ? 0 : Long.parseLong(price.getValue());
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        int bottom = y + BOX_Y + BOX_H - 19, middle = x + windowWidth / 2;
        if (PaladiumGui.inside(mouseX, mouseY, x + BOX_X, y + BOX_Y - 16, TAB_W, 16)) show(0, false, market.order());
        else if (PaladiumGui.inside(mouseX, mouseY, x + BOX_X + TAB_W + 2, y + BOX_Y - 16, TAB_W, 16)) show(0, true, market.order());
        else if (overOrder(x, y, mouseX, mouseY)) show(0, market.own(), (market.order() + 1) % ORDERS.length);
        else if (market.own() && PaladiumGui.inside(mouseX, mouseY, x + BOX_X + BOX_W - 62, bottom + 1, 56, 15) && asked() > 0) {
            ask(Action.LIST, "", asked(), view());
            price.setValue("");
        } else if (!market.own() && market.pages() > 1 && PaladiumGui.inside(mouseX, mouseY, middle - 34, bottom + 2, 68, 13)) {
            wheel(mouseX, mouseY, mouseX < middle ? -1 : 1);
        } else {
            for (int i = 0; i < market.offers().size(); i++) {
                if (!overOffer(x, y, i, mouseX, mouseY)) continue;
                ask(Action.TAKE, "", market.offers().get(i).id(), view());
                return true;
            }
            return false;
        }
        return true;
    }

    @Override
    protected void wheel(double mouseX, double mouseY, int way) {
        if (market.pages() > 1) show(Math.floorMod(market.page() + way, market.pages()), market.own(), market.order());
    }
}
