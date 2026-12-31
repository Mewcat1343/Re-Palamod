package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.content.hub.Hub.Good;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** The stall of the admin shop: the goods on the left, one's money and the chosen thing on the right. */
public class ShopScreen extends HubScreen {
    private static final int COLUMNS = 8, ROWS = 5, CELL = 20, BOX_X = 16, BOX_Y = 62, BOX_W = 178, BOX_H = 136, GRID_X = BOX_X + 8, GRID_Y = BOX_Y + 27, SIDE_X = 200, SIDE_W = 114, ITEM_Y = BOX_Y + 23, ITEM_H = BOX_H - 23;
    private static final int[] COUNTS = {1, 2, 4, 8, 16, 32, 64};
    private static Hub.Shop shop = new Hub.Shop(0, List.of(), Component.empty());
    private static int shelf;
    private int chosen = -1, scroll, amount;

    public ShopScreen() {
        super(Hub.Page.SHOP);
        message = Component.empty();
    }

    static void receive(Hub.Shop received) {
        shop = received;
        shelf = Math.max(0, Math.min(shop.shelves().size() - 1, shelf));
        if (net.minecraft.client.Minecraft.getInstance().screen instanceof ShopScreen screen && !received.message().getString().isEmpty()) screen.message = received.message();
    }

    @Override
    protected void init() {
        ask(Action.SHOW, "", 0, 0);
    }

    private List<Good> goods() {
        return shop.shelves().isEmpty() ? List.of() : shop.shelves().get(shelf).goods();
    }

    private int good(int x, int y, double mouseX, double mouseY) {
        if (!PaladiumGui.inside(mouseX, mouseY, x + GRID_X, y + GRID_Y, COLUMNS * CELL, ROWS * CELL)) return -1;
        int i = (int) (mouseX - x - GRID_X) / CELL + ((int) (mouseY - y - GRID_Y) / CELL + scroll) * COLUMNS;
        return i < goods().size() ? i : -1;
    }

    private int owned(ItemStack wanted) {
        return minecraft.player.getInventory().items.stream().filter(stack -> stack.is(wanted.getItem()) && !stack.hasTag()).mapToInt(ItemStack::getCount).sum();
    }

    @Override
    protected void frame(GuiGraphics g, int x, int y) {
        PaladiumGui.frame(g, x, y, windowWidth, windowHeight);
        PaladiumGui.sprite(g, "menu/awning_red", x + 12, y - 6, windowWidth - 24, 24);
        PaladiumGui.centeredTitle(g, title, x + windowWidth / 2.0F, y + 25, 190, PaladiumGui.RED, 0xFFB91C0C);
        Component text = Component.translatable("screen.repalamod.shop.subtitle");
        PaladiumWidgets.small(g, text, x + windowWidth / 2.0F - font.width(text) * 0.375F, y + 45, 0.75F, PaladiumGui.SLOT_EDGE);
    }

    @Override
    protected int closeY() {
        return 27;
    }

    private Component shelfName() {
        String name = shop.shelves().get(shelf).name(), key = "shop.repalamod." + name;
        return I18n.exists(key) ? Component.translatable(key) : Component.literal(name);
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        g.fill(x + BOX_X, y + BOX_Y, x + BOX_X + BOX_W, y + BOX_Y + BOX_H, 0xFF16161A);
        PaladiumWidgets.money(g, Economy.text(shop.money()), x + SIDE_X, y + BOX_Y, SIDE_W, 18);
        PaladiumWidgets.box(g, x + SIDE_X, y + ITEM_Y, SIDE_W, ITEM_H, PaladiumGui.RED);
        if (shop.shelves().isEmpty()) return;
        PaladiumWidgets.iconButton(g, "menu/left", x + GRID_X, y + BOX_Y + 6, 14, 14, 4, mouseX, mouseY, shop.shelves().size() > 1);
        PaladiumWidgets.plate(g, x + GRID_X + 17, y + BOX_Y + 6, COLUMNS * CELL - 36, 14, PaladiumWidgets.Look.GRAY, false, true);
        g.pose().pushPose();
        g.pose().translate(x + GRID_X + 20, y + BOX_Y + 7, 0);
        g.pose().scale(0.75F, 0.75F, 1);
        g.renderItem(shop.shelves().get(shelf).icon(), 0, 0);
        g.pose().popPose();
        PaladiumWidgets.fitted(g, shelfName(), x + GRID_X + 36, y + BOX_Y + 11, 84, PaladiumGui.WHITE);
        PaladiumWidgets.iconButton(g, "menu/right", x + GRID_X + COLUMNS * CELL - 16, y + BOX_Y + 6, 14, 14, 4, mouseX, mouseY, shop.shelves().size() > 1);

        List<Good> goods = goods();
        int over = good(x, y, mouseX, mouseY);
        for (int i = scroll * COLUMNS; i < Math.min(goods.size(), (scroll + ROWS) * COLUMNS); i++) {
            int cellX = x + GRID_X + i % COLUMNS * CELL, cellY = y + GRID_Y + (i / COLUMNS - scroll) * CELL;
            PaladiumGui.slot(g, cellX, cellY, i == chosen ? PaladiumGui.RED : i == over ? PaladiumGui.WHITE : 0xFF323232, i == chosen ? 0xFF3A2A28 : 0xFF232228);
            g.renderItem(goods.get(i).item(), cellX + 1, cellY + 1);
        }
        PaladiumWidgets.scrollBar(g, x + BOX_X + BOX_W - 7, y + GRID_Y, ROWS * CELL - 2, scroll, ROWS, rows());
        side(g, x + SIDE_X, y + ITEM_Y, mouseX, mouseY);
        if (over >= 0) g.renderTooltip(font, goods.get(over).item(), mouseX, mouseY);
    }

    private int rows() {
        return (goods().size() + COLUMNS - 1) / COLUMNS;
    }

    private void side(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        if (chosen < 0 || chosen >= goods().size()) {
            PaladiumWidgets.smallLines(g, Component.translatable("screen.repalamod.shop.choose"), x + 10, y + ITEM_H / 2.0F - 10, SIDE_W - 20, 0.85F, 4, PaladiumGui.MUTED);
            return;
        }
        Good good = goods().get(chosen);
        PaladiumWidgets.fitted(g, good.item().getHoverName(), x + 7, y + 8, SIDE_W - 14, PaladiumGui.WHITE);
        PaladiumGui.sprite(g, "menu/frame_red", x + 6, y + 19, 44, 44);
        g.pose().pushPose();
        g.pose().translate(x + 12, y + 25, 0);
        g.pose().scale(2, 2, 1);
        g.renderItem(good.item(), 0, 0);
        g.pose().popPose();
        price(g, "buy_price", good.buy(), 0xFFFF3939, x + 54, y + 19);
        price(g, "sell_price", good.sell(), 0xFF5ED42A, x + 54, y + 42);
        PaladiumWidgets.small(g, Component.translatable("screen.repalamod.shop.owned", owned(good.item())), x + 7, y + 68, 0.75F, PaladiumGui.MUTED);
        PaladiumWidgets.iconButton(g, "menu/left", x + 7, y + 77, 13, 13, 4, mouseX, mouseY, true);
        PaladiumWidgets.plate(g, x + 22, y + 77, 26, 13, PaladiumWidgets.Look.GRAY, false, true);
        PaladiumGui.centeredLabel(g, Component.literal(String.valueOf(COUNTS[amount])), x + 35, y + 81, PaladiumGui.WHITE);
        PaladiumWidgets.iconButton(g, "menu/right", x + 50, y + 77, 13, 13, 4, mouseX, mouseY, true);
        PaladiumWidgets.button(g, Component.translatable("screen.repalamod.shop.all"), x + 66, y + 77, 42, 13, mouseX, mouseY, good.sell() > 0 && owned(good.item()) > 0, PaladiumWidgets.Look.GREEN);
        PaladiumWidgets.button(g, Component.translatable("screen.repalamod.shop.buy"), x + 7, y + 94, 49, 14, mouseX, mouseY, good.buy() > 0 && good.buy() * COUNTS[amount] <= shop.money(), PaladiumWidgets.Look.RED);
        PaladiumWidgets.button(g, Component.translatable("screen.repalamod.shop.sell"), x + 59, y + 94, 49, 14, mouseX, mouseY, good.sell() > 0 && owned(good.item()) > 0, PaladiumWidgets.Look.GREEN);
    }

    private void price(GuiGraphics g, String word, long price, int color, int x, int y) {
        PaladiumWidgets.small(g, Component.translatable("screen.repalamod.shop." + word), x, y, 0.65F, color);
        g.fill(x, y + 7, x + 54, y + 19, 0xFF323232);
        PaladiumGui.sprite(g, "menu/dollar", x + 3, y + 10, 11, 6);
        Component text = price > 0 ? Economy.text(price * COUNTS[amount]) : Component.translatable("screen.repalamod.shop.never");
        PaladiumWidgets.fitted(g, text, x + 17, y + 11, 35, price > 0 ? PaladiumGui.WHITE : PaladiumGui.MUTED);
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        int shelves = shop.shelves().size();
        if (shelves == 0) return false;
        int turn = PaladiumGui.inside(mouseX, mouseY, x + GRID_X, y + BOX_Y + 6, 14, 14) ? -1 : PaladiumGui.inside(mouseX, mouseY, x + GRID_X + 15, y + BOX_Y + 6, COLUMNS * CELL - 17, 14) ? 1 : 0;
        if (turn != 0 && shelves > 1) {
            shelf = Math.floorMod(shelf + turn, shelves);
            chosen = -1;
            scroll = 0;
            return true;
        }
        int over = good(x, y, mouseX, mouseY);
        if (over >= 0) {
            chosen = over;
            return true;
        }
        if (chosen < 0 || chosen >= goods().size()) return false;
        Good good = goods().get(chosen);
        String id = String.valueOf(ForgeRegistries.ITEMS.getKey(good.item().getItem()));
        int side = x + SIDE_X, top = y + ITEM_Y;
        if (PaladiumGui.inside(mouseX, mouseY, side + 7, top + 77, 13, 13)) amount = Math.floorMod(amount - 1, COUNTS.length);
        else if (PaladiumGui.inside(mouseX, mouseY, side + 50, top + 77, 13, 13)) amount = (amount + 1) % COUNTS.length;
        else if (good.sell() > 0 && PaladiumGui.inside(mouseX, mouseY, side + 66, top + 77, 42, 13)) ask(Action.SELL, id, 64 * 36, 0);
        else if (good.buy() > 0 && PaladiumGui.inside(mouseX, mouseY, side + 7, top + 94, 49, 14)) ask(Action.BUY, id, COUNTS[amount], 0);
        else if (good.sell() > 0 && PaladiumGui.inside(mouseX, mouseY, side + 59, top + 94, 49, 14)) ask(Action.SELL, id, COUNTS[amount], 0);
        else return false;
        return true;
    }

    @Override
    protected void wheel(double mouseX, double mouseY, int way) {
        scroll = Math.max(0, Math.min(Math.max(0, rows() - ROWS), scroll + way));
    }
}
