package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.clicker.Clicker;
import net.mew.repalamod.content.clicker.Clicker.Machine;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.registry.ModItems;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A block to click on the left, what the nuggets buy on the right. */
public class ClickerScreen extends HubScreen {
    private static final int LEFT_X = 16, LEFT = 140, LIST_X = 164, LIST_Y = 38, ROWS_Y = 52, BLOCK_Y = 138, ROW = 19, GOLD = 0xFFEFC326, ROWS = Machine.values().length + 1, BLOCK = 64, SEND_EVERY = 8;
    private static final String[] UNITS = {"", "k", "M", "B", "T", "Qa", "Qi", "Sx"};
    private static Clicker.View view = new Clicker.View(0, new int[Machine.values().length], 0, 0, CommonComponents.EMPTY);

    private record Spark(float x, float y, long born, String text) {}

    private final List<Spark> sparks = new ArrayList<>();
    private int waiting, ticks;
    private long pressed;
    /** Shown until the next answer: the last count of the server, what the machines make and the clicks not sent yet. */
    private static double shown;
    private static long shownAt;

    public ClickerScreen() {
        super(Hub.Page.CLICKER, 400, 262);
    }

    static void receive(Clicker.View received) {
        view = received;
        shown = received.nuggets();
        shownAt = System.currentTimeMillis();
        if (net.minecraft.client.Minecraft.getInstance().screen instanceof ClickerScreen screen && !received.message().getString().isEmpty()) screen.message = received.message();
    }

    @Override
    protected void init() {
        ask(Action.SHOW, "", 0, 0);
    }

    @Override
    public void tick() {
        if (++ticks % SEND_EVERY != 0) return;
        if (waiting > 0) send();
        else if (ticks % 100 == 0) ask(Action.SHOW, "", 0, 0);
    }

    private void send() {
        ask(Action.CLICK, "", waiting, 0);
        waiting = 0;
    }

    @Override
    public void removed() {
        if (waiting > 0) send();
    }

    private double nuggets() {
        return shown + view.perSecond() * (System.currentTimeMillis() - shownAt) / 1000.0 + waiting * view.perClick();
    }

    static String text(double number) {
        int unit = 0;
        while (number >= 1000 && unit < UNITS.length - 1) {
            number /= 1000;
            unit++;
        }
        return unit == 0 ? number == Math.floor(number) ? String.valueOf((long) number) : String.format(Locale.ROOT, "%.1f", number) : String.format(Locale.ROOT, "%.2f %s", number, UNITS[unit]);
    }

    private int blockX(int x) {
        return x + LEFT_X + (LEFT - BLOCK) / 2;
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        double nuggets = nuggets();
        int left = x + LEFT_X, middle = left + LEFT / 2, top = y + LIST_Y, bottom = y + windowHeight - 16;
        g.fill(left, top, left + LEFT, bottom, PaladiumGui.PANEL);
        PaladiumGui.sprite(g, "menu/click_banner", left, top, LEFT, 54);
        String count = text(Math.floor(nuggets));
        int width = font.width(count) + 14;
        PaladiumGui.sprite(g, "menu/coin", middle - width / 2, top + 59, 11, 11);
        g.drawString(font, count, middle - width / 2 + 14, top + 61, GOLD, true);
        g.drawCenteredString(font, Component.translatable("clicker.repalamod.per_second", text(view.perSecond())), middle, top + 73, PaladiumGui.MUTED);

        boolean over = PaladiumGui.inside(mouseX, mouseY, blockX(x), y + BLOCK_Y, BLOCK, BLOCK);
        float since = (System.currentTimeMillis() - pressed) / 120.0F, size = BLOCK * (since < 1 ? 0.88F + 0.12F * since : over ? 1.05F : 1.0F);
        PaladiumGui.sprite(g, "menu/glow", middle - 46, y + BLOCK_Y - 14, 92, 92);
        g.pose().pushPose();
        g.pose().translate(middle - size / 2, y + BLOCK_Y + (BLOCK - size) / 2, 0);
        g.pose().scale(size / 16, size / 16, 1);
        g.renderItem(new ItemStack(ModBlocks.PALADIUM_ORE.get()), 0, 0);
        g.pose().popPose();
        long now = System.currentTimeMillis();
        sparks.removeIf(spark -> now - spark.born > 700);
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        if (!over) PaladiumGui.sprite(g, "menu/cursor", middle + 16, y + BLOCK_Y + 42, 20, 22);
        for (Spark spark : sparks) {
            float age = (now - spark.born) / 700.0F;
            g.drawString(font, spark.text, spark.x, spark.y - 26 * age, 0xFFFFFF | Mth.clamp((int) (255 * (1 - age)), 8, 255) << 24, true);
        }
        g.pose().popPose();
        g.drawCenteredString(font, Component.translatable("clicker.repalamod.per_click", text(view.perClick())), middle, bottom - 33, PaladiumGui.MUTED);
        PaladiumWidgets.button(g, view.cash() > 0 ? Component.translatable("clicker.repalamod.cash", Math.min(view.cash(), (long) (nuggets / Clicker.RATE))) : Component.translatable("clicker.repalamod.cash_done"),
                left + 6, bottom - 21, LEFT - 12, 16, mouseX, mouseY, view.cash() > 0 && nuggets >= Clicker.RATE, PaladiumWidgets.Look.GOLD);

        PaladiumGui.label(g, Component.translatable("clicker.repalamod.buildings"), x + LIST_X, top + 3, PaladiumGui.WHITE);
        int w = windowWidth - LIST_X - 16;
        for (int i = 0; i < ROWS; i++) {
            boolean glove = i == Machine.values().length;
            int row = y + ROWS_Y + i * ROW;
            double cost = cost(i);
            boolean possible = nuggets >= cost;
            PaladiumWidgets.row(g, x + LIST_X, row, w, ROW - 2, possible && PaladiumGui.inside(mouseX, mouseY, x + LIST_X, row, w, ROW - 2));
            g.renderItem(new ItemStack(glove ? ModItems.ENDIUM_GAUNTLET.get() : Machine.values()[i].icon.get()), x + LIST_X + 3, row);
            Component price = Component.literal(text(cost)), effect = glove ? Component.translatable("clicker.repalamod.glove.info") : Component.translatable("clicker.repalamod.per_second", text(Machine.values()[i].making));
            float scale = Math.min(0.85F, (w - 100.0F) / font.width(name(i)));
            PaladiumWidgets.small(g, name(i), x + LIST_X + 23, row + 2, scale, possible ? PaladiumGui.WHITE : PaladiumGui.MUTED);
            PaladiumWidgets.small(g, effect, x + LIST_X + 23, row + 10, Math.min(0.6F, (w - 100.0F) / font.width(effect)), PaladiumGui.MUTED);
            PaladiumGui.sprite(g, "menu/coin", x + LIST_X + w - 74, row + 5, 7, 7);
            g.drawString(font, price, x + LIST_X + w - 64, row + 5, possible ? GOLD : PaladiumGui.MUTED, false);
            String number = String.valueOf(glove ? view.glove() : view.owned()[i]);
            g.drawString(font, number, x + LIST_X + w - 5 - font.width(number), row + 5, PaladiumGui.WHITE, false);
        }
    }

    private static Component name(int i) {
        return i == Machine.values().length ? Component.translatable("clicker.repalamod.glove") : new ItemStack(Machine.values()[i].icon.get()).getHoverName();
    }

    private static double cost(int i) {
        return i == Machine.values().length ? Clicker.gloveCost(view.glove()) : Machine.values()[i].cost(view.owned()[i]);
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        if (PaladiumGui.inside(mouseX, mouseY, blockX(x), y + BLOCK_Y, BLOCK, BLOCK)) {
            waiting++;
            pressed = System.currentTimeMillis();
            if (sparks.size() < 40) sparks.add(new Spark((float) mouseX - 6 + minecraft.level.random.nextInt(12), (float) mouseY - 8, pressed, "+" + text(view.perClick())));
            return true;
        }
        if (PaladiumGui.inside(mouseX, mouseY, x + LEFT_X + 6, y + windowHeight - 37, LEFT - 12, 16)) {
            if (waiting > 0) send();
            ask(Action.SELL, "", 0, 0);
            return true;
        }
        for (int i = 0; i < ROWS; i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, x + LIST_X, y + ROWS_Y + i * ROW, windowWidth - LIST_X - 16, ROW - 2)) continue;
            if (waiting > 0) send();
            ask(Action.BUY, "", i, 0);
            return true;
        }
        return false;
    }
}
