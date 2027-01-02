package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.client.lucky.LuckyStatsScreen;
import net.mew.repalamod.content.hub.Hub.Page;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** The selection menu: one application for each window, like the ones of a phone. */
public class MenuScreen extends HubScreen {
    private static final int COLUMNS = 6, ICON = 32, PITCH_X = 46, PITCH_Y = 56, GRID_Y = 52;

    /** @param picture of the assets, or null for a coloured square with {@code item} on it */
    private record App(String name, @Nullable String picture, int color, @Nullable Supplier<? extends ItemLike> item, Supplier<Screen> open) {}

    private final List<App> apps = new ArrayList<>();

    public MenuScreen() {
        super(null, 330, 195);
        page(Page.SHOP, "shop", 0, null);
        page(Page.MARKET, "market", 0, null);
        page(Page.JOBS, "jobs", 0, null);
        page(Page.FACTION, "faction", 0, null);
        page(Page.PASS, "pass", 0, null);
        page(Page.RANKING, "ranking", 0, null);
        page(Page.ALIGNMENT, null, 0xFF2B2A33, ModItems.ORDER_VS_CHAOS_BOOK);
        page(Page.TRIXIUM, null, 0xFF564DB8, ModItems.TRIXIUM);
        page(Page.QUESTS, null, 0xFF2FA39A, () -> Items.WRITABLE_BOOK);
        page(Page.CLICKER, null, 0xFF6B1F1F, null);
        if (Profiles.current().is(Toggle.LUCKY_BLOCKS)) apps.add(new App("lucky_stats", null, 0xFFB3392C, ModBlocks.PALADIUM_LUCKY_BLOCK, () -> new LuckyStatsScreen(new MenuScreen(), null)));
        page(Page.GUIDE, null, 0xFF4B6FB5, () -> Items.KNOWLEDGE_BOOK);
    }

    private void page(Page page, @Nullable String picture, int color, @Nullable Supplier<? extends ItemLike> item) {
        if (page.in(Profiles.current())) apps.add(new App(page.name().toLowerCase(java.util.Locale.ROOT), picture, color, item, () -> of(page)));
    }

    private int app(int x, int y, double mouseX, double mouseY) {
        for (int i = 0; i < apps.size(); i++) if (PaladiumGui.inside(mouseX, mouseY, iconX(x, i), iconY(y, i), ICON, ICON + 10)) return i;
        return -1;
    }

    private static int iconX(int x, int i) {
        return x + 34 + i % COLUMNS * PITCH_X;
    }

    private static int iconY(int y, int i) {
        return y + GRID_Y + i / COLUMNS * PITCH_Y;
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        PaladiumWidgets.box(g, x + 16, y + 38, windowWidth - 32, windowHeight - 54, 0xFF2C2B33);
        int over = app(x, y, mouseX, mouseY);
        for (int i = 0; i < apps.size(); i++) {
            App app = apps.get(i);
            int left = iconX(x, i), top = iconY(y, i) - (i == over ? 1 : 0);
            if (i == over) g.fill(left - 1, top - 1, left + ICON + 1, top + ICON + 1, PaladiumGui.WHITE);
            if (app.picture != null) {
                PaladiumGui.sprite(g, "menu/" + app.picture, left, top, ICON, ICON);
            } else {
                g.fill(left, top, left + ICON, top + ICON, app.color);
                if (app.item == null) {
                    PaladiumGui.sprite(g, "menu/coin", left + 5, top + 5, 22, 22);
                } else {
                    g.pose().pushPose();
                    g.pose().translate(left + 4, top + 4, 0);
                    g.pose().scale(1.5F, 1.5F, 1);
                    g.renderFakeItem(new ItemStack(app.item.get()), 0, 0);
                    g.pose().popPose();
                }
            }
            Component name = Component.translatable("screen.repalamod." + app.name);
            float scale = Math.min(0.8F, (PITCH_X - 4) / (float) PaladiumGui.labelWidth(name));
            g.pose().pushPose();
            g.pose().translate(left + ICON / 2.0F, iconY(y, i) + ICON + 4, 0);
            g.pose().scale(scale, scale, 1);
            PaladiumGui.centeredLabel(g, name, 0, 0, i == over ? PaladiumGui.RED : PaladiumGui.WHITE);
            g.pose().popPose();
        }
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        int app = app(x, y, mouseX, mouseY);
        if (app < 0) return false;
        minecraft.setScreen(apps.get(app).open.get());
        return true;
    }
}
