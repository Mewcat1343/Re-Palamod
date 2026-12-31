package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.PaladiumGui;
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
    private static final int LEFT = 96, LIST_X = 128, LIST_Y = 42, ROW = 17, ROWS = Machine.values().length + 1, BLOCK = 64, SEND_EVERY = 8;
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
        super(Hub.Page.CLICKER);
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
        return x + 22 + (LEFT - BLOCK) / 2;
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        double nuggets = nuggets();
        Component count = Component.literal(text(Math.floor(nuggets)));
        int middle = x + 22 + LEFT / 2;
        g.fill(x + 22, y + LIST_Y, x + 22 + LEFT, y + LIST_Y + 152, PaladiumGui.PANEL);
        PaladiumGui.outline(g, x + 22, y + LIST_Y, LEFT, 152, PaladiumGui.EDGE);
        g.drawCenteredString(font, count, middle, y + LIST_Y + 8, PaladiumGui.ORANGE);
        g.drawCenteredString(font, Component.translatable("clicker.repalamod.per_second", text(view.perSecond())), middle, y + LIST_Y + 20, PaladiumGui.MUTED);

        float since = (System.currentTimeMillis() - pressed) / 120.0F, size = BLOCK * (since < 1 ? 0.88F + 0.12F * since : PaladiumGui.inside(mouseX, mouseY, blockX(x), y + LIST_Y + 36, BLOCK, BLOCK) ? 1.05F : 1.0F);
        g.pose().pushPose();
        g.pose().translate(middle - size / 2, y + LIST_Y + 36 + (BLOCK - size) / 2, 0);
        g.pose().scale(size / 16, size / 16, 1);
        g.renderItem(new ItemStack(ModBlocks.PALADIUM_ORE.get()), 0, 0);
        g.pose().popPose();
        long now = System.currentTimeMillis();
        sparks.removeIf(spark -> now - spark.born > 700);
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        for (Spark spark : sparks) {
            float age = (now - spark.born) / 700.0F;
            g.drawString(font, spark.text, spark.x, spark.y - 26 * age, 0xFFFFFF | Mth.clamp((int) (255 * (1 - age)), 8, 255) << 24, true);
        }
        g.pose().popPose();
        button(g, view.cash() > 0 ? Component.translatable("clicker.repalamod.cash", Math.min(view.cash(), (long) (nuggets / Clicker.RATE))) : Component.translatable("clicker.repalamod.cash_done"),
                x + 28, y + LIST_Y + 128, LEFT - 12, 16, mouseX, mouseY, view.cash() > 0 && nuggets >= Clicker.RATE);
        g.drawCenteredString(font, Component.translatable("clicker.repalamod.per_click", text(view.perClick())), middle, y + LIST_Y + 108, PaladiumGui.MUTED);

        int w = WIDTH - LIST_X - 20;
        for (int i = 0; i < ROWS; i++) {
            boolean glove = i == Machine.values().length;
            int top = y + LIST_Y + i * ROW;
            double cost = cost(i);
            boolean possible = nuggets >= cost, over = PaladiumGui.inside(mouseX, mouseY, x + LIST_X, top, w, ROW - 1);
            g.fill(x + LIST_X, top, x + LIST_X + w, top + ROW - 1, over && possible ? PaladiumGui.DIM : PaladiumGui.PANEL);
            PaladiumGui.outline(g, x + LIST_X, top, w, ROW - 1, possible ? PaladiumGui.RED : PaladiumGui.EDGE);
            g.pose().pushPose();
            g.pose().translate(x + LIST_X + 3, top + 2, 0);
            g.pose().scale(0.75F, 0.75F, 1);
            g.renderItem(new ItemStack(glove ? ModItems.ENDIUM_GAUNTLET.get() : Machine.values()[i].icon.get()), 0, 0);
            g.pose().popPose();
            int owned = glove ? view.glove() : view.owned()[i];
            Component price = Component.literal(text(cost));
            g.drawString(font, font.plainSubstrByWidth(name(i).getString(), w - 60 - font.width(price)), x + LIST_X + 19, top + 4, possible ? PaladiumGui.WHITE : PaladiumGui.MUTED, false);
            g.drawString(font, price, x + LIST_X + w - 34 - font.width(price), top + 4, possible ? PaladiumGui.GREEN : PaladiumGui.MUTED, false);
            String number = String.valueOf(owned);
            g.drawString(font, number, x + LIST_X + w - 5 - font.width(number), top + 4, PaladiumGui.ORANGE, false);
        }
        for (int i = 0; i < ROWS; i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, x + LIST_X, y + LIST_Y + i * ROW, w, ROW - 1)) continue;
            Component effect = i == Machine.values().length ? Component.translatable("clicker.repalamod.glove.info") : Component.translatable("clicker.repalamod.per_second", text(Machine.values()[i].making));
            g.renderComponentTooltip(font, List.of(name(i), effect.copy().withStyle(net.minecraft.ChatFormatting.GRAY)), mouseX, mouseY);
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
        if (PaladiumGui.inside(mouseX, mouseY, blockX(x), y + LIST_Y + 36, BLOCK, BLOCK)) {
            waiting++;
            pressed = System.currentTimeMillis();
            if (sparks.size() < 40) sparks.add(new Spark((float) mouseX - 6 + minecraft.level.random.nextInt(12), (float) mouseY - 8, pressed, "+" + text(view.perClick())));
            return true;
        }
        if (PaladiumGui.inside(mouseX, mouseY, x + 28, y + LIST_Y + 128, LEFT - 12, 16)) {
            if (waiting > 0) send();
            ask(Action.SELL, "", 0, 0);
            return true;
        }
        for (int i = 0; i < ROWS; i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, x + LIST_X, y + LIST_Y + i * ROW, WIDTH - LIST_X - 20, ROW - 1)) continue;
            if (waiting > 0) send();
            ask(Action.BUY, "", i, 0);
            return true;
        }
        return false;
    }
}
