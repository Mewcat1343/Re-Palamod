package net.mew.repalamod.client.golem;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumScreen;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.golem.GolemEntity;
import net.mew.repalamod.content.golem.GolemMenu;
import net.mew.repalamod.content.golem.GolemSheet;
import net.mew.repalamod.content.golem.GolemSkill;
import net.mew.repalamod.content.golem.Golems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** The golem, its level, its strength and what it wears; or the sixteen places of its bags. */
public class GolemScreen extends PaladiumScreen<GolemMenu> {
    private static final int NAV_Y = 203, NAV_W = 27, NAV_H = 21;
    private static final int[] NAV_X = {200, 230, 260};
    private static final String[] NAV = {"tree", "menu", "inventory"};

    public GolemScreen(GolemMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, menu.storage ? GolemMenu.STORAGE_WIDTH : GolemMenu.WIDTH, menu.storage ? GolemMenu.STORAGE_HEIGHT : GolemMenu.HEIGHT);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        GolemArt.sprite(g, menu.storage ? "storage" : "golem", x, y, imageWidth, imageHeight);
        GolemArt.title(g, title, x + imageWidth / 2, y + (menu.storage ? 21 : 18), menu.storage ? 170 : 190);
        PaladiumGui.closeButton(g, closeX(), closeY(), overClose(mouseX, mouseY));
        if (menu.golem != null) renderMachine(g, x, y, mouseX, mouseY);
    }

    @Override
    protected void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        GolemEntity golem = menu.golem;
        GolemSheet sheet = golem.sheet();
        if (menu.storage) {
            if (golem.mayManage(minecraft.player)) GolemArt.button(g, "nav/menu", x + 165, y + 233, NAV_W, NAV_H, mouseX, mouseY);
            return;
        }
        boolean last = sheet.level == GolemSheet.MAX_LEVEL;
        int step = GolemSheet.step(sheet.level + 1);
        GolemArt.sprite(g, "progress", x + 156, y + 67, 187, 16);
        GolemArt.part(g, "progress_full", x + 156, y + 67, 187, 16, last ? 1 : sheet.part / (float) step, false);
        GolemArt.sprite(g, "progress_foreground", x + 151, y + 50, 197, 40);
        GolemArt.shaded(g, Component.translatable("golem.repalamod.level", sheet.level, GolemSheet.MAX_LEVEL).append(last ? "" : "  -  " + sheet.part + " / " + step + " XP"), x + 249.5F, y + 72, 172, PaladiumGui.WHITE);
        PaladiumGui.centeredLabel(g, Component.literal(String.format(java.util.Locale.ROOT, "%.1f", sheet.damage())), x + 272, y + 112, PaladiumGui.WHITE);
        PaladiumWidgets.fitted(g, Component.literal(Math.round(golem.life()) + "/" + Math.round(sheet.health())), x + 303, y + 112, 33, PaladiumGui.WHITE);
        g.enableScissor(x + 82, y + 90, x + 143, y + 186);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 113, y + 178, 27, x + 113 - mouseX, y + 118 - mouseY, golem);
        g.disableScissor();
        for (int i = 0; i < NAV.length; i++) {
            if (i < 2 || sheet.has(GolemSkill.STORAGE)) GolemArt.button(g, "nav/" + NAV[i], x + NAV_X[i], y + NAV_Y, NAV_W, NAV_H, mouseX, mouseY);
        }
        if (sheet.points > 0) GolemArt.shaded(g, Component.translatable("golem.repalamod.points", sheet.points), x + 322, y + NAV_Y + 8, 64, PaladiumGui.WHITE);
    }

    @Override
    protected void renderHover(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        if (menu.storage || menu.golem == null) return;
        for (int i = 0; i < NAV.length; i++) {
            if (nav(i, mouseX, mouseY)) g.renderTooltip(font, Component.translatable("golem.repalamod.nav." + NAV[i]), mouseX, mouseY);
        }
        for (int i = 0; i < GolemSheet.GEAR; i++) {
            Slot slot = menu.slots.get(i);
            if (!slot.hasItem() && menu.getCarried().isEmpty() && PaladiumGui.inside(mouseX, mouseY, x + slot.x, y + slot.y, 16, 16)) g.renderTooltip(font, Component.translatable("golem.repalamod.gear." + i), mouseX, mouseY);
        }
    }

    private boolean nav(int i, double mouseX, double mouseY) {
        return (i < 2 || menu.golem.sheet().has(GolemSkill.STORAGE)) && PaladiumGui.inside(mouseX, mouseY, leftPos + NAV_X[i], topPos + NAV_Y, NAV_W, NAV_H);
    }

    @Override
    protected int closeX() {
        return leftPos + imageWidth / 2 + 116;
    }

    @Override
    protected int closeY() {
        return topPos + 12;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || menu.golem == null) return super.mouseClicked(mouseX, mouseY, button);
        if (menu.storage) {
            if (menu.golem.mayManage(minecraft.player) && PaladiumGui.inside(mouseX, mouseY, leftPos + 165, topPos + 233, NAV_W, NAV_H)) return open(null, Golems.Action.PROFILE);
        } else {
            if (nav(0, mouseX, mouseY)) return open(new GolemTreeScreen(menu.golem), null);
            if (nav(1, mouseX, mouseY)) return open(new GolemChoiceScreen(menu.golem), null);
            if (nav(2, mouseX, mouseY)) return open(null, Golems.Action.STORAGE);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean open(Screen next, Golems.Action asked) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        if (next == null) {
            GolemArt.ask(asked, menu.golem.getId(), 0, 0);
            return true;
        }
        minecraft.player.closeContainer();
        minecraft.setScreen(next);
        return true;
    }
}
