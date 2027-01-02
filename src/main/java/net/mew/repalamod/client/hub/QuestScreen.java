package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.quest.Mission;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.content.quest.Quests;
import net.mew.repalamod.content.quest.Quests.Quest;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.List;
import java.util.Locale;

/** The three missions of the day and the box they give together. */
public class QuestScreen extends HubScreen {
    private static final int TOP = 42, ROW = 38, BUTTON = 74;
    private static Quests.View view = new Quests.View(List.of(), false, 0, 0, CommonComponents.EMPTY);
    private static long receivedAt;

    public QuestScreen() {
        super(Hub.Page.QUESTS);
    }

    static void receive(Quests.View received) {
        view = received;
        receivedAt = System.currentTimeMillis();
        if (net.minecraft.client.Minecraft.getInstance().screen instanceof QuestScreen screen && !received.message().getString().isEmpty()) screen.message = received.message();
    }

    @Override
    protected void init() {
        ask(Action.SHOW, "", 0, 0);
    }

    /** Asked by the pages that show the quests next to something else. */
    public static void refresh() {
        net.mew.repalamod.RepalamodMod.PACKET_HANDLER.sendToServer(new Hub.Ask(Hub.Page.QUESTS, Action.SHOW, "", 0, 0));
    }

    /** One quest in a small card: a red hexagon, what it asks, what it pays and how far it is. */
    public static void card(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        var font = net.minecraft.client.Minecraft.getInstance().font;
        boolean over = PaladiumGui.inside(mouseX, mouseY, x, y, w, h);
        g.fill(x, y, x + w, y + h, over ? 0xFF222127 : 0xFF19181D);
        if (!has(i)) return;
        Quest quest = view.quests().get(i);
        boolean ready = quest.finished() && !quest.paid();
        if (ready) PaladiumGui.outline(g, x, y, w, h, over ? PaladiumGui.WHITE : PaladiumGui.GREEN);
        PaladiumGui.tinted(g, "lucky/hexagon", x + 5, y + (h - 25) / 2, 22, 25, 0x92130C);
        PaladiumGui.tinted(g, "lucky/hexagon", x + 6, y + (h - 25) / 2 + 1, 20, 23, quest.paid() ? 0x55555F : 0xEF3926);
        g.pose().pushPose();
        g.pose().translate(x + 10, y + h / 2.0F - 6, 0);
        g.pose().scale(0.75F, 0.75F, 1);
        g.renderItem(new ItemStack(icon(quest.kind())), 0, 0);
        g.pose().popPose();
        Component pay = Component.literal(String.valueOf(Quests.JOB_XP[i]));
        float payW = font.width(pay) * 0.6F + 14;
        g.fill(Math.round(x + w - payW - 3), y + 3, x + w - 3, y + 13, 0xFF2C2B30);
        PaladiumGui.sprite(g, "job/icon_" + quest.kind().job.id(), Math.round(x + w - payW - 1), y + 4, 8, 8);
        PaladiumWidgets.small(g, pay, x + w - payW + 9, y + 5.5F, 0.6F, PaladiumGui.WHITE);
        PaladiumWidgets.smallLines(g, Component.translatable("mission.repalamod." + quest.kind().id(), quest.goal()), x + 31, y + 5, (int) (w - 37 - payW), 0.6F, 3, quest.paid() ? PaladiumGui.MUTED : PaladiumGui.WHITE);
        Component count = quest.paid() ? Component.translatable("quest.repalamod.taken") : ready ? Component.translatable("quest.repalamod.take") : Component.literal(Math.min(quest.done(), quest.goal()) + "/" + quest.goal());
        float countW = font.width(count) * 0.6F;
        int bar = Math.round(w - 31 - countW - 9);
        g.fill(x + 31, y + h - 9, x + 31 + bar, y + h - 6, 0xFF323137);
        g.fill(x + 31, y + h - 9, x + 31 + Math.round(bar * Math.min(1, quest.done() / (float) quest.goal())), y + h - 6, quest.kind().job.color | 0xFF000000);
        PaladiumWidgets.small(g, count, x + w - 5 - countW, y + h - 10, 0.6F, ready ? PaladiumGui.GREEN : PaladiumGui.WHITE);
    }

    public static boolean has(int i) {
        return i < view.quests().size();
    }

    /** Takes the reward of a quest from another page. False when it has none to give. */
    public static boolean take(int i) {
        if (!has(i) || !view.quests().get(i).finished() || view.quests().get(i).paid()) return false;
        net.mew.repalamod.RepalamodMod.PACKET_HANDLER.sendToServer(new Hub.Ask(Hub.Page.QUESTS, Action.TAKE, "", i, 0));
        return true;
    }

    static Quests.View view() {
        return view;
    }

    static ItemLike icon(Mission kind) {
        return switch (kind) {
            case PALADIUM -> ModBlocks.PALADIUM_ORE.get();
            case TITANE -> ModBlocks.TITANE_ORE.get();
            case AMETHYST -> ModBlocks.AMETHYST_ORE.get();
            case DIAMOND -> Items.DIAMOND_ORE;
            case IRON -> Items.IRON_ORE;
            case COAL -> Items.COAL_ORE;
            case GOLD -> Items.GOLD_ORE;
            case REDSTONE -> Items.REDSTONE_ORE;
            case LAPIS -> Items.LAPIS_ORE;
            case CROPS -> Items.WHEAT;
            case BREEDING -> Items.EGG;
            case FISHING -> Items.FISHING_ROD;
            case ZOMBIES -> Items.ZOMBIE_HEAD;
            case SKELETONS -> Items.SKELETON_SKULL;
            case CREEPERS -> Items.CREEPER_HEAD;
            case SPIDERS -> Items.SPIDER_EYE;
            case ENDERMEN -> Items.ENDER_PEARL;
            case BLAZES -> Items.BLAZE_ROD;
            case DROWNED -> Items.TRIDENT;
            case WITHER_SKELETONS -> Items.WITHER_SKELETON_SKULL;
            case POTIONS -> Items.BREWING_STAND;
        };
    }

    private boolean allPaid() {
        return !view.quests().isEmpty() && view.quests().stream().allMatch(Quest::paid);
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        long left = Math.max(0, view.left() - (System.currentTimeMillis() - receivedAt) / 1000);
        Component wait = Component.translatable("quest.repalamod.next", String.format(Locale.ROOT, "%02d:%02d", left / 3600, left / 60 % 60));
        g.drawString(font, wait, x + WIDTH - 50 - font.width(wait), y + 18, PaladiumGui.MUTED, false);
        int w = WIDTH - 42;
        for (int i = 0; i < view.quests().size(); i++) {
            Quest quest = view.quests().get(i);
            int top = y + TOP + i * ROW;
            g.fill(x + 22, top, x + 22 + w, top + ROW - 4, PaladiumGui.PANEL);
            PaladiumGui.outline(g, x + 22, top, w, ROW - 4, quest.finished() ? quest.paid() ? PaladiumGui.EDGE : PaladiumGui.GREEN : PaladiumGui.EDGE);
            PaladiumGui.slot(g, x + 29, top + 8);
            g.renderItem(new ItemStack(icon(quest.kind())), x + 30, top + 9);
            g.drawString(font, font.plainSubstrByWidth(Component.translatable("mission.repalamod." + quest.kind().id(), quest.goal()).getString(), w - 34 - BUTTON), x + 54, top + 6, quest.paid() ? PaladiumGui.MUTED : PaladiumGui.WHITE, false);
            int bar = w - 46 - BUTTON, filled = bar * Math.min(quest.done(), quest.goal()) / quest.goal();
            g.fill(x + 54, top + 21, x + 54 + bar, top + 25, PaladiumGui.DIM);
            g.fill(x + 54, top + 21, x + 54 + filled, top + 25, quest.kind().job.color | 0xFF000000);
            String count = Math.min(quest.done(), quest.goal()) + "/" + quest.goal();
            int right = x + 22 + w - 6;
            if (quest.finished()) {
                button(g, Component.translatable(quest.paid() ? "quest.repalamod.taken" : "quest.repalamod.take"), right - BUTTON, top + 9, BUTTON, 16, mouseX, mouseY, !quest.paid());
            } else {
                g.drawString(font, count, right - font.width(count), top + 6, PaladiumGui.SLOT_EDGE, false);
                Component pay = Profiles.current().is(Toggle.ECONOMY) ? Economy.text(Quests.MONEY[i]) : Component.literal(Quests.JOB_XP[i] + " XP");
                g.drawString(font, pay, right - font.width(pay), top + 19, PaladiumGui.GREEN, false);
            }
        }
        int top = y + TOP + Quests.COUNT * ROW;
        g.fill(x + 22, top, x + 22 + w, top + ROW - 4, PaladiumGui.PANEL);
        PaladiumGui.outline(g, x + 22, top, w, ROW - 4, allPaid() && !view.boxTaken() ? PaladiumGui.ORANGE : PaladiumGui.EDGE);
        g.renderItem(new ItemStack(ModItems.GIFT.get()), x + 30, top + 9);
        g.drawString(font, Component.translatable("quest.repalamod.box"), x + 54, top + 6, PaladiumGui.WHITE, false);
        // one square for each day of the week
        int days = view.streak() == 0 ? 0 : (view.streak() - 1) % Quests.WEEK + 1;
        for (int i = 0; i < Quests.WEEK; i++) {
            g.fill(x + 54 + i * 9, top + 19, x + 61 + i * 9, top + 26, i < days ? PaladiumGui.ORANGE : PaladiumGui.DIM);
        }
        g.drawString(font, Component.translatable("quest.repalamod.streak", view.streak()), x + 54 + Quests.WEEK * 9 + 5, top + 19, PaladiumGui.MUTED, false);
        button(g, Component.translatable(view.boxTaken() ? "quest.repalamod.taken" : "quest.repalamod.take"), x + 22 + w - 6 - BUTTON, top + 9, BUTTON, 16, mouseX, mouseY, allPaid() && !view.boxTaken());
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        for (int i = 0; i <= Quests.COUNT; i++) {
            if (!PaladiumGui.inside(mouseX, mouseY, x + WIDTH - 26 - BUTTON, y + TOP + i * ROW + 9, BUTTON, 16)) continue;
            boolean ready = i == Quests.COUNT ? allPaid() && !view.boxTaken() : i < view.quests().size() && view.quests().get(i).finished() && !view.quests().get(i).paid();
            if (ready) ask(Action.TAKE, "", i, 0);
            return ready;
        }
        return false;
    }
}
