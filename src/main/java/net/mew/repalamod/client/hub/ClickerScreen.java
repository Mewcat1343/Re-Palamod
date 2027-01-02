package net.mew.repalamod.client.hub;

import com.mojang.math.Axis;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.clicker.Clicker;
import net.mew.repalamod.content.clicker.Clicker.Machine;
import net.mew.repalamod.content.clicker.ClickerShop;
import net.mew.repalamod.content.clicker.Upgrade;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.hub.Hub.Action;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/** The thing to click on the left, Namuu's shop or the upgrades in the middle, the buildings on the right. */
public class ClickerScreen extends HubScreen {
    private static final int W = 480, H = 270, SIDE = 127, MIDDLE = 138, MIDDLE_W = 204, RIGHT = W - SIDE, GOLD = 0xFFEFC326;
    private static final int CLICK_Y = 104, CLICK = 84, LIST_X = RIGHT + 9, LIST_W = SIDE - 21, LIST_Y = 32, ROW = 24, ROWS = 9, STRIP_Y = H - 42, STRIP = 7, NODE_W = 21, NODE_H = 23, SHELF_W = 99, SHELF_H = 66, SHELF_Y = 69, SHELF_ROW = 70, NAVY = 0xFF25407F, GRID = 8, GRID_ROWS = 7, GRID_Y = 30, GRID_ROW = 26, SEND_EVERY = 8;
    /** Base, light, sides, shade and foot of a button. */
    private static final int[] RED = {0xFFEF3926, 0xFFF96E5F, 0xFFBA2313, 0xFFAA2719, 0xFF92130C}, GRAY = {0xFF434350, 0xFF757587, 0xFF3B3B47, 0xFF2A2A33, 0xFF222227}, BLUE = {0xFF265EEF, 0xFF5F9DF9, 0xFF1356BA, 0xFF194AAA, 0xFF0C3292};
    /** The left panel, by the choice of the player. */
    private static final int[] PANELS = {0xFF292C2D, 0xFF2B2140, 0xFF1B3A2A, 0xFF1D2F4E, 0xFF4A1E1E, 0xFF4A3A16};
    private static final String[] UNITS = {"", "k", "M", "B", "T", "Qa", "Qi", "Sx", "Sp", "Oc"};
    private static Clicker.View view = new Clicker.View(0, 0, new int[Machine.values().length], new BitSet(), 0, 0, 0, List.of(), 0, 0, CommonComponents.EMPTY);

    private record Spark(float x, float y, long born, String text) {}

    private final List<Spark> sparks = new ArrayList<>();
    private int waiting, ticks, listScroll, gridScroll;
    private long pressed;
    private boolean upgrades;
    /** Shown until the next answer: the last count of the server, what the buildings make and the clicks not sent yet. */
    private static double shown;
    private static long shownAt;

    public ClickerScreen() {
        super(Hub.Page.CLICKER, W, H);
    }

    static void receive(Clicker.View received) {
        view = received;
        shown = received.nuggets();
        shownAt = System.currentTimeMillis();
        if (Minecraft.getInstance().screen instanceof ClickerScreen screen && !received.message().getString().isEmpty()) screen.message = received.message();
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

    private static net.minecraft.network.chat.MutableComponent word(String key, Object... values) {
        return Component.translatable("clicker.repalamod." + key, values);
    }

    // --- Drawing ------------------------------------------------------------------------------------------------------

    @Override
    protected void frame(GuiGraphics g, int x, int y) {
        panel(g, x + SIDE, y, W - 2 * SIDE, NAVY);
        panel(g, x, y, SIDE, PANELS[Mth.clamp(view.color(), 0, PANELS.length - 1)]);
        panel(g, x + RIGHT, y, SIDE, 0xFF661F1F);
    }

    private static void panel(GuiGraphics g, int x, int y, int width, int color) {
        int edge = 0xFF000000 | (color & 0xFEFEFE) >> 1;
        g.fill(x, y, x + width, y + H, edge);
        g.fill(x + 3, y + 3, x + width - 3, y + H - 3, color);
        // a fill leaves the blending off
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        for (int i = 0; i < width - 6; i += 13) for (int j = 0; j < H - 6; j += 26) {
            int w = Math.min(13, width - 6 - i), h = Math.min(26, H - 6 - j);
            g.blit(PaladiumGui.texture("clicker/pattern"), x + 3 + i, y + 3 + j, 0, 0, w, h, 13, 26);
        }
    }

    private static void plate(GuiGraphics g, int x, int y, int w, int h, int[] colors, boolean over) {
        if (over) g.fill(x - 1, y - 1, x + w + 1, y + h + 1, PaladiumGui.WHITE);
        g.fill(x, y, x + w, y + h, colors[0]);
        g.fill(x, y, x + w, y + 1, colors[1]);
        g.fill(x, y, x + 1, y + h, colors[2]);
        g.fill(x + w - 1, y, x + w, y + h, colors[2]);
        g.fill(x, y + h - 3, x + w, y + h - 2, colors[3]);
        g.fill(x, y + h - 2, x + w, y + h, colors[4]);
    }

    private static void item(GuiGraphics g, ItemStack stack, float x, float y, float size) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(size / 16, size / 16, size < 16 ? 1 : 0.5F);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }

    /** In the font of the titles, around {@code x}. */
    private static void big(GuiGraphics g, Component text, float x, float y, float scale, int most) {
        float fit = Math.min(scale, most / (float) Math.max(1, PaladiumGui.titleWidth(text)));
        g.pose().pushPose();
        g.pose().translate(x - PaladiumGui.titleWidth(text) * fit / 2, y + 15 * (scale - fit) / 2, 0);
        g.pose().scale(fit, fit, 1);
        PaladiumGui.title(g, text, 0, 0, 1000, PaladiumGui.WHITE, 0x60000000);
        g.pose().popPose();
    }

    private static void centered(GuiGraphics g, Component text, float x, float y, float scale, int color) {
        PaladiumWidgets.small(g, text, x - Minecraft.getInstance().font.width(text) * scale / 2, y, scale, color);
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        double nuggets = nuggets();
        List<Component> tip = new ArrayList<>();
        left(g, x, y, nuggets, mouseX, mouseY, partialTick);
        if (upgrades) grid(g, x + MIDDLE, y, nuggets, mouseX, mouseY, tip);
        else shop(g, x + MIDDLE, y, nuggets, mouseX, mouseY, tip);
        strip(g, x + MIDDLE, y + STRIP_Y, nuggets, mouseX, mouseY, tip);
        buildings(g, x, y, nuggets, mouseX, mouseY, tip);
        if (!tip.isEmpty()) g.renderComponentTooltip(font, tip, mouseX, mouseY);
    }

    private void left(GuiGraphics g, int x, int y, double nuggets, int mouseX, int mouseY, float partialTick) {
        int middle = x + SIDE / 2;
        PaladiumGui.title(g, title, x + 8, y + 15, SIDE - 16, GOLD, 0xFFB9740C);
        PaladiumGui.sprite(g, "clicker/banner", x + 1, y + 30, SIDE - 2, 44);
        PaladiumGui.centeredLabel(g, Component.literal(text(Math.floor(nuggets))), middle, y + 52, GOLD);
        centered(g, word("per_second", text(view.perSecond())), middle, y + 61, 0.7F, GOLD);

        ItemStack clicked = new ItemStack(Clicker.skin(view.skin()));
        long now = System.currentTimeMillis();
        if (view.perSecond() > 0) for (int i = 0; i < 22; i++) {
            long life = 3600 + i * 230, at = now + i * 1700L, turn = at / life;
            float part = at % life / (float) life, size = (9 + i % 4 * 3) * Math.min(1, Math.min(part, 1 - part) * 8);
            float side = (Long.hashCode(turn * 0x9E3779B97F4A7C15L + i * 0xC2B2AE3D27D4EB4FL) >>> 8) % 1000 / 1000.0F;
            if (size > 0.5F) item(g, clicked, x + 8 + side * (SIDE - 26), y + 78 + part * 142, size);
        }
        g.pose().pushPose();
        g.pose().translate(0, 0, 160);
        PaladiumGui.sprite(g, "clicker/overlay", x + 2, y + 76, SIDE - 4, H - 86);
        float centerY = y + CLICK_Y + CLICK / 2.0F;
        g.pose().pushPose();
        g.pose().translate(middle, centerY, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(now / 20 % 360));
        PaladiumGui.sprite(g, "clicker/glow", -52, -52, 104, 104);
        g.pose().popPose();
        boolean over = PaladiumGui.inside(mouseX, mouseY, middle - CLICK / 2, y + CLICK_Y, CLICK, CLICK);
        float since = (now - pressed) / 120.0F, size = 54 * (since < 1 ? 0.88F + 0.12F * since : over ? 1.08F : 1.0F);
        item(g, clicked, middle - size / 2, centerY - size / 2, size);
        sparks.removeIf(spark -> now - spark.born > 700);
        g.pose().translate(0, 0, 60);
        for (Spark spark : sparks) {
            float age = (now - spark.born) / 700.0F;
            g.drawString(font, spark.text, spark.x, spark.y - 26 * age, 0xFFFFFF | Mth.clamp((int) (255 * (1 - age)), 8, 255) << 24, true);
        }
        // the choices of the player: what is clicked on, and the colour of the panel
        boolean several = skins().size() > 1;
        int row = y + 193;
        g.drawString(font, "<", x + 9, row, several ? PaladiumGui.WHITE : 0xFF55555F, false);
        g.drawString(font, ">", x + SIDE - 15, row, several ? PaladiumGui.WHITE : 0xFF55555F, false);
        Component name = clicked.getHoverName();
        centered(g, name, middle, row + 1, Math.min(0.75F, (SIDE - 38.0F) / font.width(name)), PaladiumGui.WHITE);
        for (int i = 0; i < PANELS.length; i++) {
            int at = middle - PANELS.length * 6 + i * 12;
            g.fill(at, row + 12, at + 10, row + 19, i == view.color() ? PaladiumGui.WHITE : 0xFF111114);
            g.fill(at + 1, row + 13, at + 9, row + 18, PANELS[i]);
        }
        centered(g, word("per_click", text(view.perClick())), middle, y + 218, 0.75F, PaladiumGui.MUTED);
        long cash = Math.min(view.cash(), (long) (nuggets / Clicker.RATE));
        PaladiumWidgets.button(g, view.cash() > 0 ? word("cash", cash) : word("cash_done"), x + 9, y + H - 30, SIDE - 18, 15, mouseX, mouseY, cash > 0, PaladiumWidgets.Look.GOLD);
        g.pose().popPose();
    }

    /** The ore and the buildings that one owns. */
    private static List<Integer> skins() {
        return IntStream.rangeClosed(0, Machine.values().length).filter(i -> i == 0 || view.owned()[i - 1] > 0).boxed().toList();
    }

    private void shop(GuiGraphics g, int x, int y, double nuggets, int mouseX, int mouseY, List<Component> tip) {
        g.fill(x, y + 9, x + MIDDLE_W, y + 62, 0x4D000000);
        PaladiumGui.sprite(g, "clicker/namuu", x + 10, y + 13, 52, 47);
        PaladiumGui.title(g, word("shop"), x + 74, y + 17, MIDDLE_W - 80, GOLD, 0xFFB9740C);
        PaladiumWidgets.smallLines(g, word("shop.info"), x + 74, y + 34, MIDDLE_W - 82, 0.75F, 3, PaladiumGui.WHITE);
        boolean jobs = view.offers().size() > ClickerShop.JOBS;
        for (int first = 0; first < (jobs ? ClickerShop.ALL : ClickerShop.JOBS); first += 4) shelf(g, shelfX(x, first), slotY(y, first) - 21, first, 4, first < ClickerShop.WEEKLY ? "weekly" : first < ClickerShop.JOBS ? "daily" : "jobs", nuggets, mouseX, mouseY, tip);
    }

    private static int shelfX(int x, int offer) {
        // without the jobs, the shelf of the day stands alone in the middle
        if (offer >= ClickerShop.WEEKLY && view.offers().size() <= ClickerShop.JOBS) return x + (MIDDLE_W - SHELF_W) / 2;
        return offer / 4 % 2 == 0 ? x : x + MIDDLE_W - SHELF_W;
    }

    private static int slotX(int x, int offer) {
        return shelfX(x, offer) + 15 + offer % 4 * 18;
    }

    private static int slotY(int y, int offer) {
        return y + SHELF_Y + (offer < ClickerShop.WEEKLY ? 0 : SHELF_ROW) + 21;
    }

    private void shelf(GuiGraphics g, int x, int y, int first, int count, String kind, double nuggets, int mouseX, int mouseY, List<Component> tip) {
        PaladiumGui.sprite(g, "clicker/" + kind, x, y, SHELF_W, SHELF_H);
        big(g, word(kind), x + SHELF_W / 2.0F, y + 2.8F, 0.55F, 72);
        long left = Math.max(0, ("daily".equals(kind) ? view.day() : view.week()) - (System.currentTimeMillis() - shownAt) / 1000);
        big(g, word("ends", left >= 86400 ? word("days", left / 86400, left / 3600 % 24) : Component.literal(String.format(Locale.ROOT, "%02d:%02d", left / 3600, left / 60 % 60))), x + SHELF_W / 2.0F, y + 58.3F, 0.38F, 60);
        for (int i = 0; i < count && first + i < view.offers().size(); i++) {
            ClickerShop.Offer offer = view.offers().get(first + i);
            int slotX = x + 15 + i * 18, slotY = y + 21;
            boolean over = PaladiumGui.inside(mouseX, mouseY, slotX, slotY, 16, 16), possible = offer.left() > 0 && nuggets >= offer.price();
            PaladiumGui.sprite(g, "clicker/slot", slotX - 1, slotY - 1, 18, 18);
            item(g, offer.stack(), slotX + 2, slotY + 1.5F, 12);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            if (offer.stack().getCount() > 1) PaladiumWidgets.small(g, Component.literal(String.valueOf(offer.stack().getCount())), slotX + 15.5F - font.width(String.valueOf(offer.stack().getCount())) * 0.6F, slotY + 10.5F, 0.6F, PaladiumGui.WHITE);
            if (!possible) g.fill(slotX, slotY, slotX + 16, slotY + 16, 0x80101014);
            if (over) PaladiumGui.outline(g, slotX - 1, slotY - 1, 18, 18, GOLD);
            g.pose().popPose();
            if (!over) continue;
            tip.add(Component.literal(offer.stack().getCount() + " ").append(offer.stack().getHoverName()));
            if (offer.left() <= 0) {
                tip.add(word("sold_out").withStyle(ChatFormatting.RED));
                continue;
            }
            tip.add(word("price", text(offer.price())).withStyle(possible ? ChatFormatting.GREEN : ChatFormatting.RED));
            tip.add(word("left", offer.left()).withStyle(ChatFormatting.GRAY));
        }
    }

    /** The upgrades of each type under its name, by lines. */
    private static List<Object> lines() {
        List<Object> lines = new ArrayList<>();
        for (Upgrade.Type type : Upgrade.Type.values()) {
            lines.add(type);
            List<Integer> all = IntStream.range(0, Upgrade.ALL.size()).filter(i -> Upgrade.ALL.get(i).type() == type).boxed().toList();
            for (int i = 0; i < all.size(); i += GRID) lines.add(all.subList(i, Math.min(all.size(), i + GRID)));
        }
        return lines;
    }

    private void grid(GuiGraphics g, int x, int y, double nuggets, int mouseX, int mouseY, List<Component> tip) {
        PaladiumGui.title(g, word("upgrades"), x + 2, y + 14, MIDDLE_W - 10, PaladiumGui.WHITE, 0xFF5B5B5B);
        g.fill(x, y + GRID_Y - 2, x + MIDDLE_W, y + GRID_Y + GRID_ROWS * GRID_ROW + 2, 0x4D000000);
        List<Object> lines = lines();
        for (int i = gridScroll; i < Math.min(lines.size(), gridScroll + GRID_ROWS); i++) {
            int row = y + GRID_Y + (i - gridScroll) * GRID_ROW;
            if (lines.get(i) instanceof Upgrade.Type type) {
                g.drawString(font, word("type." + type.name().toLowerCase(Locale.ROOT)), x + 6, row + 11, PaladiumGui.WHITE, false);
                g.fill(x + 5, row + 21, x + MIDDLE_W - 9, row + 22, PaladiumGui.WHITE);
            } else {
                List<?> numbers = (List<?>) lines.get(i);
                for (int j = 0; j < numbers.size(); j++) node(g, (Integer) numbers.get(j), x + 5 + j * (NODE_W + 3), row + 1, nuggets, mouseX, mouseY, tip);
            }
        }
        PaladiumWidgets.scrollBar(g, x + MIDDLE_W - 5, y + GRID_Y, GRID_ROWS * GRID_ROW, gridScroll, GRID_ROWS, lines.size());
    }

    private void node(GuiGraphics g, int number, int x, int y, double nuggets, int mouseX, int mouseY, List<Component> tip) {
        Upgrade upgrade = Upgrade.ALL.get(number);
        boolean bought = view.upgrades().get(number), open = bought || upgrade.open(view.owned(), view.all()), possible = open && !bought && nuggets >= upgrade.price(), over = PaladiumGui.inside(mouseX, mouseY, x, y, NODE_W, NODE_H);
        plate(g, x, y, NODE_W, NODE_H, bought ? BLUE : possible ? RED : GRAY, over);
        if (open) item(g, new ItemStack(upgrade.icon().get()), x + 3.5F, y + 3, 14);
        else PaladiumGui.sprite(g, "clicker/unknown", x + 5, y + 5, 11, 11);
        if (!over) return;
        String type = upgrade.type().name().toLowerCase(Locale.ROOT);
        Component target = upgrade.type() == Upgrade.Type.CATEGORY ? word("category." + upgrade.target()) : name(Machine.values()[upgrade.target()]);
        Component before = upgrade.type() == Upgrade.Type.POSTERIOR ? name(Machine.values()[upgrade.target() - 1]) : target;
        tip.add(open ? word("upgrade." + type, target, upgrade.place() + 1).withStyle(ChatFormatting.GOLD) : Component.literal("???").withStyle(ChatFormatting.GRAY));
        if (open) tip.add(word("upgrade." + type + ".info", Math.round(upgrade.modifier() * 100), target, before).withStyle(ChatFormatting.GRAY));
        if (upgrade.earned() > 0) tip.add(condition(view.all() >= upgrade.earned(), word("needs.all", text(upgrade.earned()))));
        if (upgrade.owned() > 0) tip.add(condition(view.owned()[upgrade.target()] >= upgrade.owned(), word("needs.owned", upgrade.owned(), name(Machine.values()[upgrade.target()]))));
        tip.add(bought ? word("owned").withStyle(ChatFormatting.BLUE) : word("price", text(upgrade.price())).withStyle(nuggets >= upgrade.price() ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    private static Component condition(boolean met, Component text) {
        return Component.literal(met ? "\u2714 " : "\u2718 ").append(text).withStyle(met ? ChatFormatting.GREEN : ChatFormatting.RED);
    }

    private static Component name(Machine machine) {
        return new ItemStack(machine.icon.get()).getHoverName();
    }

    /** The next seven: those that can be paid for, then the open ones, then the others, the cheapest first. */
    private static List<Integer> next(double nuggets) {
        return IntStream.range(0, Upgrade.ALL.size()).filter(i -> !view.upgrades().get(i)).boxed().sorted(Comparator.comparingInt((Integer i) -> {
            Upgrade upgrade = Upgrade.ALL.get(i);
            return !upgrade.open(view.owned(), view.all()) ? 2 : nuggets < upgrade.price() ? 1 : 0;
        }).thenComparingDouble(i -> Upgrade.ALL.get(i).price())).limit(STRIP).toList();
    }

    private void strip(GuiGraphics g, int x, int y, double nuggets, int mouseX, int mouseY, List<Component> tip) {
        if (!upgrades) PaladiumGui.title(g, word("upgrades"), x, y - 17, 120, PaladiumGui.WHITE, 0xFF5B5B5B);
        g.fill(x, y, x + MIDDLE_W, y + 30, 0x4D000000);
        PaladiumGui.outline(g, x, y, MIDDLE_W, 30, 0x80FFFFFF);
        List<Integer> next = next(nuggets);
        for (int i = 0; i < next.size(); i++) node(g, next.get(i), x + 5 + i * (NODE_W + 3), y + 3, nuggets, mouseX, mouseY, tip);
        g.fill(x + 175, y + 5, x + 176, y + 25, PaladiumGui.WHITE);
        boolean over = PaladiumGui.inside(mouseX, mouseY, x + 180, y + 4, 20, 21);
        plate(g, x + 181, y + 5, 18, 19, RED, over);
        PaladiumGui.sprite(g, upgrades ? "clicker/arrow_down" : "clicker/arrow_up", x + 185, y + 8, 10, 10);
        if (over) tip.add(word(upgrades ? "shop" : "all_upgrades"));
    }

    private void buildings(GuiGraphics g, int x, int y, double nuggets, int mouseX, int mouseY, List<Component> tip) {
        PaladiumGui.title(g, word("buildings"), x + LIST_X, y + 17, 76, PaladiumGui.WHITE, 0xFF5B5B5B);
        Machine[] machines = Machine.values();
        for (int i = listScroll; i < Math.min(machines.length, listScroll + ROWS); i++) {
            Machine machine = machines[i];
            int row = y + LIST_Y + (i - listScroll) * ROW, owned = view.owned()[i];
            boolean open = open(i), possible = open && nuggets >= machine.cost(owned), over = PaladiumGui.inside(mouseX, mouseY, x + LIST_X, row, LIST_W, ROW - 2);
            plate(g, x + LIST_X, row, LIST_W, ROW - 2, possible ? RED : GRAY, possible && over);
            if (!open) {
                PaladiumGui.sprite(g, "clicker/unknown", x + LIST_X + 6, row + 4, 11, 11);
                g.drawString(font, "???", x + LIST_X + 25, row + 6, PaladiumGui.MUTED, false);
                continue;
            }
            g.renderItem(new ItemStack(machine.icon.get()), x + LIST_X + 4, row + 1);
            Component name = name(machine);
            String count = String.valueOf(owned);
            count = owned < 10 ? "0" + count : count;
            int room = LIST_W - 36 - Math.round(PaladiumGui.titleWidth(Component.literal(count)) * 0.8F);
            PaladiumWidgets.small(g, name, x + LIST_X + 24, row + 3, Math.min(0.75F, room / (float) font.width(name)), PaladiumGui.WHITE);
            PaladiumGui.sprite(g, "menu/coin", x + LIST_X + 24, row + 11, 6, 6);
            PaladiumWidgets.small(g, Component.literal(text(machine.cost(owned))), x + LIST_X + 32, row + 11, 0.75F, possible ? GOLD : PaladiumGui.SLOT_EDGE);
            g.pose().pushPose();
            g.pose().translate(x + LIST_X + LIST_W - 5 - PaladiumGui.titleWidth(Component.literal(count)) * 0.7F, row + 5.5F, 0);
            g.pose().scale(0.7F, 0.7F, 1);
            PaladiumGui.title(g, Component.literal(count), 0, 0, 100, PaladiumGui.WHITE, 0xFF8C8C96);
            g.pose().popPose();
            if (!over) continue;
            tip.add(name.copy().withStyle(ChatFormatting.GOLD));
            tip.add(word("building.each", text(owned == 0 ? machine.making : view.perSecond(machine) / owned)).withStyle(ChatFormatting.GRAY));
            if (owned > 0) tip.add(word("building.all", text(view.perSecond(machine)), view.perSecond() <= 0 ? 0 : Math.round(100 * view.perSecond(machine) / view.perSecond())).withStyle(ChatFormatting.GRAY));
            tip.add(word("price", text(machine.cost(owned))).withStyle(possible ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
        PaladiumWidgets.scrollBar(g, x + W - 9, y + LIST_Y, ROWS * ROW - 2, listScroll, ROWS, machines.length);
    }

    /** A building shows its name once one owns the one before it. */
    private static boolean open(int machine) {
        return machine == 0 || view.owned()[machine] > 0 || view.owned()[machine - 1] > 0;
    }

    // --- Clicks -------------------------------------------------------------------------------------------------------

    private void buy(long what, long kind) {
        if (waiting > 0) send();
        ask(Action.BUY, "", what, kind);
    }

    /** Any button of the mouse gathers nuggets. */
    @Override
    protected boolean other(int x, int y, double mouseX, double mouseY) {
        if (!PaladiumGui.inside(mouseX, mouseY, x + SIDE / 2 - CLICK / 2, y + CLICK_Y, CLICK, CLICK)) return false;
        waiting++;
        pressed = System.currentTimeMillis();
        if (sparks.size() < 40) sparks.add(new Spark((float) mouseX - 6 + minecraft.level.random.nextInt(12), (float) mouseY - 8, pressed, "+" + text(view.perClick())));
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ITEM_PICKUP, 2.0F, 0.1F));
        return true;
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        int middle = x + SIDE / 2;
        if (other(x, y, mouseX, mouseY)) return false;
        int row = y + 193;
        if (PaladiumGui.inside(mouseX, mouseY, x + 4, row - 3, SIDE - 8, 13) && skins().size() > 1) {
            List<Integer> skins = skins();
            int at = Math.max(0, skins.indexOf(view.skin())) + (mouseX < middle ? -1 : 1);
            ask(Action.LIST, "", skins.get(Math.floorMod(at, skins.size())), view.color());
            return true;
        }
        for (int i = 0; i < PANELS.length; i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, middle - PANELS.length * 6 + i * 12, row + 11, 11, 9)) continue;
            ask(Action.LIST, "", view.skin(), i);
            return true;
        }
        if (PaladiumGui.inside(mouseX, mouseY, x + 9, y + H - 30, SIDE - 18, 15)) {
            if (waiting > 0) send();
            ask(Action.SELL, "", 0, 0);
            return true;
        }
        for (int i = listScroll; i < Math.min(Machine.values().length, listScroll + ROWS); i++) {
            if (!open(i) || !PaladiumGui.inside(mouseX, mouseY, x + LIST_X, y + LIST_Y + (i - listScroll) * ROW, LIST_W, ROW - 2)) continue;
            buy(i, 0);
            return true;
        }
        int left = x + MIDDLE, strip = y + STRIP_Y;
        if (PaladiumGui.inside(mouseX, mouseY, left + 180, strip + 4, 20, 21)) {
            upgrades = !upgrades;
            return true;
        }
        List<Integer> next = next(nuggets());
        for (int i = 0; i < next.size(); i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, left + 5 + i * (NODE_W + 3), strip + 3, NODE_W, NODE_H)) continue;
            buy(next.get(i), 1);
            return true;
        }
        if (upgrades) {
            List<Object> lines = lines();
            for (int i = gridScroll; i < Math.min(lines.size(), gridScroll + GRID_ROWS); i++) {
                if (!(lines.get(i) instanceof List<?> numbers)) continue;
                for (int j = 0; j < numbers.size(); j++) {
                    if (!PaladiumGui.inside(mouseX, mouseY, left + 5 + j * (NODE_W + 3), y + GRID_Y + 1 + (i - gridScroll) * GRID_ROW, NODE_W, NODE_H)) continue;
                    buy((Integer) numbers.get(j), 1);
                    return true;
                }
            }
            return false;
        }
        for (int i = 0; i < view.offers().size(); i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, slotX(left, i), slotY(y, i), 16, 16)) continue;
            buy(i, 2);
            return true;
        }
        return false;
    }

    @Override
    protected void wheel(double mouseX, double mouseY, int way) {
        int x = left();
        if (mouseX >= x + RIGHT) listScroll = Mth.clamp(listScroll + way, 0, Math.max(0, Machine.values().length - ROWS));
        else if (upgrades && mouseX >= x + MIDDLE) gridScroll = Mth.clamp(gridScroll + way, 0, Math.max(0, lines().size() - GRID_ROWS));
    }

    @Override
    protected int closeX() {
        return W - 21;
    }
}
