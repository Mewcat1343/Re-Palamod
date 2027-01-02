package net.mew.repalamod.client.lucky;

import net.mew.repalamod.client.gui.MenuEffects;
import net.mew.repalamod.profile.Profiles;
import com.mojang.blaze3d.systems.RenderSystem;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.gui.InterfaceSize;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.lucky.LuckyEvent;
import net.mew.repalamod.content.lucky.LuckyPool;
import net.mew.repalamod.content.lucky.LuckyStats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The events met in the lucky blocks: first the kinds of blocks, then the events of one of them with their four rewards. */
public class LuckyStatsScreen extends Screen implements InterfaceSize.Sized {
    private static final int WIDTH = 330, HEIGHT = 214, ROW = 18, ROWS = 6, COLUMNS = 2, HEX_WIDTH = 37, HEX_HEIGHT = 40, TROPHY_WIDTH = 28, TROPHY_HEIGHT = 30;
    private static final int[] COLORS = {0xE23A2A, 0xF2E02A, 0x9A9AA6, 0xFF8A1F, 0x37B24D, 0xFF9BD2, 0x8BD450, 0x4DA3FF, 0x2F7DE1, 0xFFC94D, 0xB07B4A, 0x8E7CFF, 0x7A2FB0};
    @Nullable
    private final Screen parent;
    @Nullable
    private LuckyPool pool;
    @Nullable
    private LuckyStats.View view;
    private int first;

    public LuckyStatsScreen(@Nullable Screen parent, @Nullable LuckyPool pool) {
        super(Component.translatable("screen.repalamod.lucky_stats"));
        this.parent = parent;
        this.pool = pool;
    }

    static void receive(LuckyStats.View view) {
        if (Minecraft.getInstance().screen instanceof LuckyStatsScreen screen && view.pool() == screen.pool) screen.view = view;
    }

    @Override
    protected void init() {
        if (pool != null) ask(-1);
    }

    private void ask(int claim) {
        RepalamodMod.PACKET_HANDLER.sendToServer(new LuckyStats.Ask(pool, claim));
    }

    private void show(@Nullable LuckyPool next) {
        pool = next;
        view = null;
        first = 0;
        if (pool != null) ask(-1);
    }

    static ItemStack block(LuckyPool pool) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(RepalamodMod.id(pool.name().toLowerCase(Locale.ROOT) + "_lucky_block")));
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return Math.max(0, (height - HEIGHT) / 2);
    }

    private static int[] hexagon(int i) {
        return new int[] {18 + i % 7 * (HEX_WIDTH + 6), 66 + i / 7 * (HEX_HEIGHT + 10)};
    }

    private static int trophyX(int tier) {
        return 186 + tier * (TROPHY_WIDTH + 5);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        MenuEffects.background(this, g);
        int x = left(), y = top();
        PaladiumGui.frame(g, x, y, WIDTH, HEIGHT);
        PaladiumGui.title(g, title, x + 21, y + 15, 180);
        PaladiumGui.closeButton(g, x + WIDTH - 27, y + 17, over(mouseX, mouseY, WIDTH - 27, 17, 10, 10));
        PaladiumGui.sprite(g, over(mouseX, mouseY, WIDTH - 41, 17, 10, 10) ? "back_hover" : "back", x + WIDTH - 41, y + 17, 10, 10);
        if (pool == null) kinds(g, x, y, mouseX, mouseY);
        else events(g, x, y, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void kinds(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        PaladiumWidgets.fitted(g, Component.translatable("screen.repalamod.lucky_stats.choose"), x + 21, y + 38, WIDTH - 42, PaladiumGui.MUTED);
        LuckyPool hovered = null;
        for (LuckyPool each : LuckyPool.values()) {
            int[] at = hexagon(each.ordinal());
            boolean over = over(mouseX, mouseY, at[0], at[1], HEX_WIDTH, HEX_HEIGHT);
            tinted(g, "lucky/hexagon", x + at[0], y + at[1], over ? 0x55555F : 0x3A3A42);
            tinted(g, "lucky/hexagon_edge", x + at[0], y + at[1], COLORS[each.ordinal()]);
            g.renderItem(block(each), x + at[0] + (HEX_WIDTH - 16) / 2, y + at[1] + 12);
            if (over) hovered = each;
        }
        if (hovered != null) g.renderTooltip(font, block(hovered).getHoverName(), mouseX, mouseY);
    }

    private static void tinted(GuiGraphics g, String sprite, int x, int y, int color) {
        RenderSystem.setShaderColor((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F, 1.0F);
        PaladiumGui.sprite(g, sprite, x, y, HEX_WIDTH, HEX_HEIGHT);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void events(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        List<LuckyEvent> events = pool.happening(Profiles.current());
        int seen = view == null ? 0 : view.count();
        g.renderItem(block(pool), x + 20, y + 38);
        PaladiumWidgets.fitted(g, block(pool).getHoverName(), x + 41, y + 38, 130, PaladiumGui.WHITE);
        PaladiumWidgets.bar(g, x + 41, y + 48, 130, 5, seen / (float) events.size());
        PaladiumGui.label(g, Component.literal(seen + "/" + events.size() + "  " + String.format(Locale.ROOT, "%.1f", 100.0F * seen / events.size()) + "%"), x + 41, y + 57, PaladiumGui.MUTED);
        List<Component> tooltip = new ArrayList<>();
        for (int tier = 0; tier < LuckyStats.TIERS; tier++) {
            boolean taken = view != null && (view.claimed() >> tier & 1) != 0, ready = LuckyStats.reached(pool, seen, tier);
            PaladiumGui.sprite(g, "lucky/tier" + tier + (taken ? "_claimed" : ready ? "_available" : "_locked"), x + trophyX(tier), y + 36, TROPHY_WIDTH, TROPHY_HEIGHT);
            if (!over(mouseX, mouseY, trophyX(tier), 36, TROPHY_WIDTH, TROPHY_HEIGHT)) continue;
            tooltip.add(Component.literal((tier + 1) * 25 + "%"));
            for (ItemStack reward : LuckyStats.rewards(pool, tier)) tooltip.add(Component.literal(reward.getCount() + " x ").append(reward.getHoverName()));
            tooltip.add(Component.translatable("screen.repalamod.lucky_stats." + (taken ? "taken" : ready ? "take" : "locked")).withStyle(style -> style.withColor(ready && !taken ? PaladiumGui.GREEN : PaladiumGui.MUTED)));
        }
        for (int i = first * COLUMNS; i < Math.min(events.size(), (first + ROWS) * COLUMNS); i++) {
            LuckyEvent event = events.get(i);
            boolean met = view != null && view.seen().contains(pool.events().indexOf(event));
            int at = x + 18 + i % COLUMNS * 145, row = y + 76 + (i / COLUMNS - first) * (ROW + 2);
            PaladiumWidgets.row(g, at, row, 142, ROW, false);
            // those that were never met stay grey
            if (!met) RenderSystem.setShaderColor(0.35F, 0.35F, 0.35F, 1.0F);
            LuckyClient.icon(g, event, at + 3, row + 2, 14);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            PaladiumWidgets.fitted(g, event.name(), at + 21, row + 7, 86, met ? LuckyClient.color(event) : PaladiumGui.MUTED);
            String chance = String.format(Locale.ROOT, "%.2f%%", 100.0D * event.chance());
            PaladiumGui.label(g, Component.literal(chance), at + 138 - PaladiumGui.labelWidth(Component.literal(chance)), row + 7, PaladiumGui.MUTED);
        }
        PaladiumWidgets.scrollBar(g, x + WIDTH - 20, y + 76, ROWS * (ROW + 2) - 2, first, ROWS, rows());
        if (!tooltip.isEmpty()) g.renderComponentTooltip(font, tooltip, mouseX, mouseY);
    }

    private int rows() {
        return pool == null ? 0 : (pool.happening(Profiles.current()).size() + COLUMNS - 1) / COLUMNS;
    }

    private boolean over(double mouseX, double mouseY, int x, int y, int w, int h) {
        return PaladiumGui.inside(mouseX, mouseY, left() + x, top() + y, w, h);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        first = Math.max(0, Math.min(Math.max(0, rows() - ROWS), first - (int) Math.signum(amount)));
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        boolean used = true;
        if (over(mouseX, mouseY, WIDTH - 27, 17, 10, 10)) minecraft.setScreen(null);
        else if (over(mouseX, mouseY, WIDTH - 41, 17, 10, 10)) back();
        else used = pool == null ? pressKind(mouseX, mouseY) : pressTrophy(mouseX, mouseY);
        if (used) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        return used || super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean pressKind(double mouseX, double mouseY) {
        for (LuckyPool each : LuckyPool.values()) {
            int[] at = hexagon(each.ordinal());
            if (!over(mouseX, mouseY, at[0], at[1], HEX_WIDTH, HEX_HEIGHT)) continue;
            show(each);
            return true;
        }
        return false;
    }

    private boolean pressTrophy(double mouseX, double mouseY) {
        for (int tier = 0; tier < LuckyStats.TIERS; tier++) {
            if (!over(mouseX, mouseY, trophyX(tier), 36, TROPHY_WIDTH, TROPHY_HEIGHT)) continue;
            ask(tier);
            return true;
        }
        return false;
    }

    /** From the events to the kinds, then to the screen before. */
    private void back() {
        if (pool != null) show(null);
        else minecraft.setScreen(parent);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public int windowWidth() {
        return WIDTH;
    }

    @Override
    public int windowHeight() {
        return HEIGHT;
    }
}
