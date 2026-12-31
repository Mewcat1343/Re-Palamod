package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.content.hub.Hub.Good;
import net.mew.repalamod.content.hub.Hub.Shelf;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** Shelves on the left, their goods in the middle, what is done with the chosen one on the right. */
public class ShopScreen extends HubScreen {
    private static final int COLUMNS = 6, ROWS = 6, CELL = 20, GRID_X = 52, GRID_Y = 42, SIDE_X = 184;
    private static final int[] COUNTS = {1, 16, 64};
    private static Hub.Shop shop = new Hub.Shop(0, List.of(), Component.empty());
    private static int shelf;
    private int chosen = -1, scroll;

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
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        money(g, shop.money(), x, y);
        List<Shelf> shelves = shop.shelves();
        for (int i = 0; i < shelves.size(); i++) {
            int tab = y + GRID_Y + i * 22;
            PaladiumGui.slot(g, x + 22, tab, i == shelf ? PaladiumGui.RED : PaladiumGui.EDGE, PaladiumGui.SLOT);
            g.renderItem(shelves.get(i).icon(), x + 23, tab + 1);
        }
        List<Good> goods = goods();
        for (int i = scroll * COLUMNS; i < Math.min(goods.size(), (scroll + ROWS) * COLUMNS); i++) {
            int cellX = x + GRID_X + i % COLUMNS * CELL, cellY = y + GRID_Y + (i / COLUMNS - scroll) * CELL;
            PaladiumGui.slot(g, cellX, cellY, i == chosen ? PaladiumGui.RED : PaladiumGui.EDGE, PaladiumGui.SLOT);
            g.renderItem(goods.get(i).item(), cellX + 1, cellY + 1);
        }
        side(g, x + SIDE_X, y + GRID_Y, mouseX, mouseY);
        int rows = (goods.size() + COLUMNS - 1) / COLUMNS;
        if (rows > ROWS) {
            g.fill(x + GRID_X + COLUMNS * CELL, y + GRID_Y, x + GRID_X + COLUMNS * CELL + 2, y + GRID_Y + ROWS * CELL - 2, PaladiumGui.SLOT);
            int length = (ROWS * CELL - 2) * ROWS / rows, start = (ROWS * CELL - 2) * scroll / rows;
            g.fill(x + GRID_X + COLUMNS * CELL, y + GRID_Y + start, x + GRID_X + COLUMNS * CELL + 2, y + GRID_Y + start + length, PaladiumGui.SLOT_EDGE);
        }
        for (int i = 0; i < shelves.size(); i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, x + 22, y + GRID_Y + i * 22, 18, 18)) continue;
            String key = "shop.repalamod." + shelves.get(i).name();
            g.renderTooltip(font, I18n.exists(key) ? Component.translatable(key) : Component.literal(shelves.get(i).name()), mouseX, mouseY);
        }
        int over = good(x, y, mouseX, mouseY);
        if (over >= 0) g.renderTooltip(font, goods.get(over).item(), mouseX, mouseY);
    }

    private void side(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int w = WIDTH - SIDE_X - 20;
        g.fill(x, y, x + w, y + 138, PaladiumGui.PANEL);
        PaladiumGui.outline(g, x, y, w, 138, PaladiumGui.EDGE);
        if (chosen < 0 || chosen >= goods().size()) {
            int line = y + 40;
            for (var part : font.split(Component.translatable("screen.repalamod.shop.choose"), w - 16)) {
                g.drawString(font, part, x + 8, line, PaladiumGui.MUTED, false);
                line += 10;
            }
            return;
        }
        Good good = goods().get(chosen);
        PaladiumGui.slot(g, x + 6, y + 6);
        g.renderItem(good.item(), x + 7, y + 7);
        g.drawString(font, font.plainSubstrByWidth(good.item().getHoverName().getString(), w - 34), x + 28, y + 6, PaladiumGui.WHITE, false);
        g.drawString(font, Component.translatable("screen.repalamod.shop.owned", owned(good.item())), x + 28, y + 16, PaladiumGui.MUTED, false);
        trade(g, "buy", good.buy(), x + 6, y + 32, w - 12, mouseX, mouseY, count -> good.buy() * count <= shop.money());
        trade(g, "sell", good.sell(), x + 6, y + 82, w - 12, mouseX, mouseY, count -> owned(good.item()) > 0);
    }

    private void trade(GuiGraphics g, String word, long price, int x, int y, int w, int mouseX, int mouseY, java.util.function.IntPredicate possible) {
        PaladiumGui.label(g, Component.translatable("screen.repalamod.shop." + word), x, y + 3, PaladiumGui.WHITE);
        Component text = price > 0 ? Economy.text(price) : Component.translatable("screen.repalamod.shop.never");
        g.drawString(font, text, x + w - font.width(text), y, price > 0 ? PaladiumGui.GREEN : PaladiumGui.MUTED, false);
        if (price <= 0) return;
        for (int i = 0; i < COUNTS.length; i++) button(g, Component.literal("x" + COUNTS[i]), x + i * 40, y + 14, 36, 16, mouseX, mouseY, possible.test(COUNTS[i]));
        if (word.equals("sell")) button(g, Component.translatable("screen.repalamod.shop.all"), x, y + 33, 116, 14, mouseX, mouseY, possible.test(1));
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        for (int i = 0; i < shop.shelves().size(); i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, x + 22, y + GRID_Y + i * 22, 18, 18)) continue;
            shelf = i;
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
        int side = x + SIDE_X + 6, top = y + GRID_Y;
        for (int i = 0; i < COUNTS.length; i++) {
            if (good.buy() > 0 && PaladiumGui.inside(mouseX, mouseY, side + i * 40, top + 46, 36, 16)) ask(Action.BUY, id, COUNTS[i], 0);
            else if (good.sell() > 0 && PaladiumGui.inside(mouseX, mouseY, side + i * 40, top + 96, 36, 16)) ask(Action.SELL, id, COUNTS[i], 0);
            else continue;
            return true;
        }
        if (good.sell() <= 0 || !PaladiumGui.inside(mouseX, mouseY, side, top + 115, 116, 14)) return false;
        ask(Action.SELL, id, 64 * 36, 0);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        int rows = (goods().size() + COLUMNS - 1) / COLUMNS;
        scroll = Math.max(0, Math.min(Math.max(0, rows - ROWS), scroll - (int) Math.signum(amount)));
        return true;
    }
}
