package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.Heads;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.content.quest.Trixium;
import net.mew.repalamod.content.quest.Trixium.Line;
import net.mew.repalamod.content.quest.Trixium.Reward;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Purple as on Paladium: the road of the rewards with the button to give trixium, or the best players and factions. */
public class TrixiumScreen extends HubScreen {
    private static final int W = 420, H = 236, HEAD = 27, VIOLET = 0xFF564DB8, PALE = 0xFF6B70D3, BLUE = 0xFF1B3788, NIGHT = 0xFF1F2585;
    private static final int ROAD_Y = 55, ROAD_H = 118, LINE_Y = 116, PITCH = 82, FIRST = 62, SWITCH_X = 324, SWITCH_W = 68, GIVE_W = 86, GIVE_X = (W - GIVE_W) / 2, GIVE_Y = 192;
    private static final int LEFT = 12, CARD_Y = 37, CARD_H = 188, LIST_W = 142, LIST_Y = 60, ROW = 12, LIST_H = 156, MIDDLE = 163, MIDDLE_W = 97, RIGHT = 269, FACTION_ROW = 26;
    private static final int BOX_W = 176, BOX_H = 112, BOX_X = (W - BOX_W) / 2, BOX_Y = 62, SLOT = 34;
    private static Trixium.View view = new Trixium.View(0, 0, 0, List.of(), "", 0, 0, List.of(), CommonComponents.EMPTY);

    private final boolean ranking;
    private boolean giving;
    private float scroll, goal, factionScroll;
    private boolean placed;
    private long frame = System.currentTimeMillis();

    public TrixiumScreen() {
        this(false);
    }

    public TrixiumScreen(boolean ranking) {
        super(Hub.Page.TRIXIUM, W, H);
        this.ranking = ranking;
    }

    static void receive(Trixium.View received) {
        view = received;
        if (net.minecraft.client.Minecraft.getInstance().screen instanceof TrixiumScreen screen && !received.message().getString().isEmpty()) screen.message = received.message();
    }

    /** For the photos of the interface. */
    public void openGiving() {
        giving = true;
    }

    @Override
    protected void init() {
        ask(Action.SHOW, "", 0, 0);
    }

    private static Component word(String key, Object... values) {
        return Component.translatable("trixium.repalamod." + key, values);
    }

    private static Component number(long amount) {
        return Component.literal(String.format(Locale.ROOT, "%,d", amount).replace(',', ' '));
    }

    private static Component bold(Component text) {
        return text.copy().withStyle(ChatFormatting.BOLD);
    }

    /** A filled rectangle without its four corners. */
    private static void card(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + 2, y + h - 2, color);
        g.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + 1, x + 2, y + 2, color);
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, color);
        g.fill(x + 1, y + h - 2, x + 2, y + h - 1, color);
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, color);
    }

    private static void centered(GuiGraphics g, Component text, float x, float y, float scale, int color) {
        PaladiumWidgets.small(g, text, x - net.minecraft.client.Minecraft.getInstance().font.width(text) * scale / 2, y, scale, color);
    }

    // --- Drawing ------------------------------------------------------------------------------------------------------

    @Override
    protected void frame(GuiGraphics g, int x, int y) {
        // from light blue to violet, in thin upright bands
        for (int i = 0; i < 60; i++) {
            float part = i / 59.0F;
            g.fill(x + i * 7, y, x + i * 7 + 7, y + H, 0xFF000000 | (int) Mth.lerp(part, 0x7F, 0x9B) << 16 | (int) Mth.lerp(part, 0xB0, 0x80) << 8 | (int) Mth.lerp(part, 0xFC, 0xF8));
        }
        g.setColor(1, 1, 1, 0.55F);
        PaladiumGui.sprite(g, "trixium/background", x, y, W, H);
        g.setColor(1, 1, 1, 1);
        g.fill(x, y, x + W, y + HEAD, VIOLET);
        PaladiumGui.sprite(g, "trixium/trixium", x + 12, y + 6, 15, 15);
        PaladiumGui.title(g, title, x + 33, y + 7, 180, PaladiumGui.WHITE, 0xFF3F388F);
    }

    @Override
    protected int closeX() {
        return W - 17;
    }

    @Override
    protected int closeY() {
        return 8;
    }

    /** The house of the other windows would stand under the white button. */
    private static boolean overSwitch(int x, int y, double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, x + SWITCH_X - 14, y + 5, SWITCH_W, 17);
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        int switchX = x + SWITCH_X - 14;
        boolean over = overSwitch(x, y, mouseX, mouseY);
        card(g, switchX, y + 5, SWITCH_W, 17, over ? 0xFFE4E2FF : PaladiumGui.WHITE);
        Component text = bold(word(ranking ? "deposit" : "ranking"));
        centered(g, text, switchX + SWITCH_W / 2.0F, y + 11, Math.min(0.7F, (SWITCH_W - 8.0F) / font.width(text)), 0xFF5A5A5A);
        long now = System.currentTimeMillis();
        scroll = Math.abs(goal - scroll) < 0.3F ? goal : Mth.lerp(1 - (float) Math.exp((frame - now) / 70.0), scroll, goal);
        frame = now;
        if (ranking) ranking(g, x, y);
        else road(g, x, y, mouseX, mouseY);
    }

    /** One diamond for each reward on a line that lights up to where the player is. */
    private void road(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        List<Reward> rewards = Trixium.REWARDS;
        if (!placed) {
            placed = true;
            int next = 0;
            while (next < rewards.size() - 1 && (view.claimed() >> next & 1) != 0) next++;
            goal = scroll = limit((next - 1) * PITCH);
        }
        g.fill(x, y + ROAD_Y, x + W, y + ROAD_Y + ROAD_H, VIOLET);
        PaladiumWidgets.small(g, bold(word("rewards")), x + 12, y + ROAD_Y + 10, 1, PaladiumGui.WHITE);
        card(g, x + W - 82, y + ROAD_Y + 7, 72, 17, PALE);
        PaladiumGui.sprite(g, "trixium/trixium", x + W - 77, y + ROAD_Y + 11, 9, 9);
        PaladiumWidgets.small(g, bold(number(view.own())), x + W - 64, y + ROAD_Y + 12, 0.9F, PaladiumGui.WHITE);

        List<Component> tip = new ArrayList<>();
        boolean free = !giving;
        PaladiumGui.clip(g, x, y + ROAD_Y, W, ROAD_H);
        g.fill(x, y + LINE_Y - 1, x + W, y + LINE_Y + 2, PALE);
        g.fill(x, y + LINE_Y - 1, Math.round(x + Mth.clamp(reached() - scroll, 0, W)), y + LINE_Y + 2, 0xFF37D46C);
        for (int i = 0; i < rewards.size(); i++) {
            Reward reward = rewards.get(i);
            float center = x + FIRST + i * PITCH - scroll;
            if (center < x - 30 || center > x + W + 30) continue;
            boolean taken = (view.claimed() >> i & 1) != 0, ready = !taken && view.own() >= reward.amount(), over = free && PaladiumGui.inside(mouseX, mouseY, Math.round(center) - 20, y + LINE_Y - 20, 40, 40);
            float beat = ready ? 1 + 0.05F * Mth.sin(System.currentTimeMillis() % 1200 / 1200.0F * Mth.TWO_PI) : over ? 1.05F : 1;
            g.pose().pushPose();
            g.pose().translate(center, y + LINE_Y + 0.5F, 0);
            g.pose().scale(beat, beat, 1);
            PaladiumGui.tinted(g, "trixium/diamond", -19, -19, 38, 38, VIOLET);
            PaladiumGui.tinted(g, "trixium/outline", -19, -19, 38, 38, ready ? 0xFF37D46C : over ? PaladiumGui.WHITE : 0xFF7C80E2);
            PaladiumGui.tinted(g, "trixium/diamond", -16, -16, 32, 32, taken ? 0xFF2FA757 : 0xFF8784F0);
            PaladiumGui.tinted(g, "trixium/diamond", -15, -15, 30, 30, taken ? 0xFF2A8F4C : 0xFF6F78D8);
            List<ItemStack> gifts = reward.stacks();
            g.pose().pushPose();
            g.pose().translate(-7, -7, 0);
            g.pose().scale(0.875F, 0.875F, 0.5F);
            g.renderItem(gifts.get(0), 0, 0);
            g.renderItemDecorations(font, gifts.get(0), 0, 0);
            g.pose().popPose();
            g.pose().popPose();
            centered(g, bold(number(reward.amount())), center, y + LINE_Y + 25, 0.8F, ready ? 0xFF7CF5A4 : PaladiumGui.WHITE);
            if (!over) continue;
            for (ItemStack gift : gifts) tip.add(Component.literal(gift.getCount() + " ").append(gift.getHoverName()));
            tip.add((taken ? word("done") : ready ? word("take") : word("missing", number(reward.amount() - view.own()))).copy().withStyle(taken || ready ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        }
        g.disableScissor();

        boolean overGive = free && PaladiumGui.inside(mouseX, mouseY, x + GIVE_X, y + GIVE_Y, GIVE_W, 18);
        card(g, x + GIVE_X, y + GIVE_Y, GIVE_W, 18, overGive ? 0xFF4BE88A : 0xFF30D96D);
        Component add = bold(word("add"));
        centered(g, add, x + W / 2.0F, y + GIVE_Y + 6, Math.min(0.75F, (GIVE_W - 10.0F) / font.width(add)), PaladiumGui.WHITE);
        if (giving) giving(g, x, y, mouseX, mouseY);
        if (!tip.isEmpty()) g.renderComponentTooltip(font, tip, mouseX, mouseY);
    }

    /** Where the amount of the player stands on the road, in points. */
    private static float reached() {
        float before = 0;
        for (int i = 0; i < Trixium.REWARDS.size(); i++) {
            int amount = Trixium.REWARDS.get(i).amount();
            if (view.own() < amount) return i == 0 ? FIRST * view.own() / (float) amount : FIRST + (i - 1 + (view.own() - before) / (amount - before)) * PITCH;
            before = amount;
        }
        return Float.MAX_VALUE;
    }

    private static Item item(int slot) {
        return slot == 1 ? ModBlocks.TRIXIUM_BLOCK.get().asItem() : ModItems.TRIXIUM.get();
    }

    private static int slotX(int x, int slot) {
        return x + BOX_X + 42 + slot * 58;
    }

    private int count(int slot) {
        return minecraft.player.getInventory().countItem(item(slot));
    }

    /** What is in the bag: one click gives a stack. */
    private void giving(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(x, y, x + W, y + H, 0x90100C30);
        int left = x + BOX_X, top = y + BOX_Y;
        card(g, left - 1, top - 1, BOX_W + 2, BOX_H + 2, 0xFF8784F0);
        card(g, left, top, BOX_W, BOX_H, VIOLET);
        centered(g, bold(word("add")), x + W / 2.0F, top + 8, 1, PaladiumGui.WHITE);
        boolean overClose = overBoxClose(x, y, mouseX, mouseY);
        PaladiumGui.sprite(g, overClose ? "trixium/close_hover" : "trixium/close", left + BOX_W - 15, top + 5, 10, 10);
        for (int slot = 0; slot < 2; slot++) {
            int at = slotX(x, slot), count = count(slot);
            boolean over = PaladiumGui.inside(mouseX, mouseY, at, top + 24, SLOT, SLOT);
            PaladiumGui.sprite(g, over ? "trixium/slot_hover" : "trixium/slot", at, top + 24, SLOT, SLOT);
            g.pose().pushPose();
            g.pose().translate(at + 5, top + 29, 0);
            g.pose().scale(1.5F, 1.5F, 0.5F);
            g.renderItem(new ItemStack(item(slot)), 0, 0);
            g.pose().popPose();
            g.pose().pushPose();
            g.pose().translate(0, 0, 160);
            if (count == 0) g.fill(at + 2, top + 26, at + SLOT - 2, top + 22 + SLOT, 0x901F2585);
            g.pose().popPose();
            centered(g, bold(number(count)), at + SLOT / 2.0F, top + 62, 0.8F, count == 0 ? 0xFF9A98E0 : PaladiumGui.WHITE);
        }
        centered(g, word("help"), x + W / 2.0F, top + 74, Math.min(0.65F, (BOX_W - 12.0F) / font.width(word("help"))), 0xFFC9C7FF);
        boolean any = count(0) + count(1) > 0, over = any && overAll(x, y, mouseX, mouseY);
        card(g, x + GIVE_X, top + 87, GIVE_W, 17, !any ? PALE : over ? 0xFF4BE88A : 0xFF30D96D);
        Component all = bold(word("all"));
        centered(g, all, x + W / 2.0F, top + 93, Math.min(0.75F, (GIVE_W - 8.0F) / font.width(all)), any ? PaladiumGui.WHITE : 0xFFB5B3F0);
        g.pose().popPose();
    }

    private static boolean overAll(int x, int y, double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, x + GIVE_X, y + BOX_Y + 87, GIVE_W, 17);
    }

    private static boolean overBoxClose(int x, int y, double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, x + BOX_X + BOX_W - 15, y + BOX_Y + 5, 10, 10);
    }

    private void ranking(GuiGraphics g, int x, int y) {
        // the best players
        card(g, x + LEFT, y + CARD_Y, LIST_W, CARD_H, VIOLET);
        centered(g, bold(word("players")), x + LEFT + LIST_W / 2.0F, y + CARD_Y + 8, 0.9F, PaladiumGui.WHITE);
        PaladiumGui.clip(g, x + LEFT, y + LIST_Y, LIST_W, LIST_H);
        for (int i = (int) scroll / ROW; i < view.players().size() && i * ROW - scroll < LIST_H; i++) {
            Line line = view.players().get(i);
            int left = x + LEFT, row = Math.round(y + LIST_Y + i * ROW - scroll);
            if (i % 2 == 0) g.fill(left, row, left + LIST_W, row + ROW, BLUE);
            centered(g, bold(Component.literal(String.valueOf(i + 1))), left + 9, row + 3, 0.7F, i == 0 ? 0xFFFFD36B : PaladiumGui.WHITE);
            Heads.draw(g, line.head(), left + 18, row + 1, 10);
            Component amount = bold(number(line.amount()));
            float right = left + LIST_W - 17 - font.width(amount) * 0.7F;
            PaladiumWidgets.small(g, Component.literal(font.plainSubstrByWidth(line.name(), (int) ((right - left - 34) / 0.7F))), left + 32, row + 3, 0.7F, i + 1 == view.place() ? 0xFFFFD36B : PaladiumGui.WHITE);
            PaladiumWidgets.small(g, amount, right, row + 3, 0.7F, PaladiumGui.WHITE);
            PaladiumGui.sprite(g, "trixium/trixium", left + LIST_W - 15, row + 2, 7, 7);
        }
        g.disableScissor();
        scroller(g, x + LEFT + LIST_W - 4, y, scroll, view.players().size() * ROW);
        if (view.players().isEmpty()) centered(g, Component.translatable("ranking.repalamod.nobody"), x + LEFT + LIST_W / 2.0F, y + 120, 0.75F, 0xFFC9C7FF);

        // the player, then the faction
        String me = minecraft.player.getGameProfile().getName();
        card(g, x + MIDDLE, y + CARD_Y, MIDDLE_W, 90, VIOLET);
        Heads.draw(g, me, x + MIDDLE + MIDDLE_W / 2 - 10, y + CARD_Y + 8, 20);
        own(g, x + MIDDLE, y + CARD_Y + 33, me, view.place(), view.own());
        card(g, x + MIDDLE, y + CARD_Y + 98, MIDDLE_W, 90, VIOLET);
        PaladiumGui.sprite(g, "trixium/none", x + MIDDLE + MIDDLE_W / 2 - 11, y + CARD_Y + 105, 22, 22);
        if (!view.faction().isEmpty()) shield(g, x + MIDDLE + MIDDLE_W / 2, y + CARD_Y + 104, 24, view.faction());
        own(g, x + MIDDLE, y + CARD_Y + 131, view.faction().isEmpty() ? word("no_faction").getString() : view.faction(), view.factionPlace(), view.factionOwn());

        // the best factions
        card(g, x + RIGHT, y + CARD_Y, LIST_W, CARD_H, VIOLET);
        centered(g, bold(word("factions")), x + RIGHT + LIST_W / 2.0F, y + CARD_Y + 8, 0.9F, PaladiumGui.WHITE);
        PaladiumGui.clip(g, x + RIGHT, y + LIST_Y, LIST_W, LIST_H);
        for (int i = 0; i < view.factions().size(); i++) {
            Line line = view.factions().get(i);
            int left = x + RIGHT, row = Math.round(y + LIST_Y + i * FACTION_ROW - factionScroll);
            centered(g, bold(Component.literal(String.valueOf(i + 1))), left + 10, row + 9, 0.9F, i == 0 ? 0xFFFFD36B : PaladiumGui.WHITE);
            shield(g, left + 30, row + 2, 20, line.name());
            PaladiumWidgets.small(g, Component.literal(font.plainSubstrByWidth(line.name(), 110)), left + 45, row + 5, 0.75F, PaladiumGui.WHITE);
            PaladiumGui.sprite(g, "trixium/trixium", left + 45, row + 13, 6, 6);
            PaladiumWidgets.small(g, bold(number(line.amount())), left + 53, row + 13, 0.75F, PaladiumGui.WHITE);
        }
        g.disableScissor();
        scroller(g, x + RIGHT + LIST_W - 4, y, factionScroll, view.factions().size() * FACTION_ROW);
        if (view.factions().isEmpty()) centered(g, Component.translatable("ranking.repalamod.nobody"), x + RIGHT + LIST_W / 2.0F, y + 120, 0.75F, 0xFFC9C7FF);
    }

    private void own(GuiGraphics g, int x, int y, String name, int place, long amount) {
        Component title = bold(Component.literal(name));
        centered(g, title, x + MIDDLE_W / 2.0F, y, Math.min(0.9F, (MIDDLE_W - 8.0F) / font.width(title)), PaladiumGui.WHITE);
        for (int i = 0; i < 2; i++) {
            int row = y + 14 + i * 15;
            g.fill(x, row, x + MIDDLE_W, row + 12, NIGHT);
            PaladiumWidgets.small(g, word(i == 0 ? "place" : "amount"), x + 10, row + 3, 0.7F, 0xFFD9D8FF);
            Component value = bold(i == 0 ? place == 0 ? Component.literal("-") : Component.literal("#" + place) : number(amount));
            PaladiumWidgets.small(g, value, x + MIDDLE_W - 18 - font.width(value) * 0.75F, row + 3, 0.75F, PaladiumGui.WHITE);
            if (i == 1) PaladiumGui.sprite(g, "trixium/trixium", x + MIDDLE_W - 15, row + 3, 7, 7);
        }
    }

    /** A shield in a colour of its own, with the first letter of the faction. */
    private void shield(GuiGraphics g, int centerX, int y, int size, String name) {
        int color = 0xFF000000 | Mth.hsvToRgb(Math.floorMod(name.hashCode(), 360) / 360.0F, 0.65F, 0.8F);
        int half = size / 2 - 1;
        for (int i = 0; i < size; i++) {
            // straight sides, then a point
            int w = i < size * 0.55F ? half : Math.round(half * (float) Math.sqrt(Math.max(0, 1 - (i - size * 0.55F) / (size * 0.45F))));
            g.fill(centerX - w - 1, y + i, centerX + w + 1, y + i + 1, 0xFF17143F);
            if (i > 0 && w > 1) {
                g.fill(centerX - w, y + i, centerX, y + i + 1, color);
                g.fill(centerX, y + i, centerX + w, y + i + 1, 0xFF000000 | (color >> 1 & 0x7F7F7F) + (color >> 2 & 0x3F3F3F));
            }
        }
        centered(g, bold(Component.literal(name.substring(0, 1).toUpperCase(Locale.ROOT))), centerX, y + size * 0.27F, size / 20.0F, PaladiumGui.WHITE);
    }

    private static void scroller(GuiGraphics g, int x, int y, float scroll, int length) {
        if (length <= LIST_H) return;
        int thumb = Math.max(14, LIST_H * LIST_H / length), top = Math.round((LIST_H - thumb) * scroll / (length - LIST_H));
        g.fill(x, y + LIST_Y, x + 2, y + LIST_Y + LIST_H, 0xFF16076E);
        g.fill(x, y + LIST_Y + top, x + 2, y + LIST_Y + top + thumb, 0xFF7C8AE8);
    }

    // --- Clicks -------------------------------------------------------------------------------------------------------

    private float limit(float wanted) {
        return Mth.clamp(wanted, 0, Math.max(0, ranking ? view.players().size() * ROW - LIST_H : 2 * FIRST + (Trixium.REWARDS.size() - 1) * PITCH - W));
    }

    @Override
    protected void wheel(double mouseX, double mouseY, int way) {
        if (giving) return;
        if (ranking && mouseX >= left() + RIGHT) factionScroll = Mth.clamp(factionScroll + way * FACTION_ROW, 0, Math.max(0, view.factions().size() * FACTION_ROW - LIST_H));
        else goal = limit(goal + way * (ranking ? 2 * ROW : PITCH));
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        if (giving) {
            if (overBoxClose(x, y, mouseX, mouseY) || !PaladiumGui.inside(mouseX, mouseY, x + BOX_X, y + BOX_Y, BOX_W, BOX_H)) {
                giving = false;
                return true;
            }
            for (int slot = 0; slot < 2; slot++) {
                if (count(slot) == 0 || !PaladiumGui.inside(mouseX, mouseY, slotX(x, slot), y + BOX_Y + 24, SLOT, SLOT)) continue;
                ask(Action.SELL, "", slot, 64);
                return true;
            }
            if (!overAll(x, y, mouseX, mouseY) || count(0) + count(1) == 0) return false;
            for (int slot = 0; slot < 2; slot++) if (count(slot) > 0) ask(Action.SELL, "", slot, count(slot));
            return true;
        }
        if (overSwitch(x, y, mouseX, mouseY)) {
            minecraft.setScreen(new TrixiumScreen(!ranking));
            return true;
        }
        if (ranking) return false;
        if (PaladiumGui.inside(mouseX, mouseY, x + GIVE_X, y + GIVE_Y, GIVE_W, 18)) {
            giving = true;
            return true;
        }
        for (int i = 0; i < Trixium.REWARDS.size(); i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, Math.round(x + FIRST + i * PITCH - scroll) - 20, y + LINE_Y - 20, 40, 40)) continue;
            if ((view.claimed() >> i & 1) != 0 || view.own() < Trixium.REWARDS.get(i).amount()) return false;
            ask(Action.TAKE, "", i, 0);
            return true;
        }
        return false;
    }
}
