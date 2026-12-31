package net.mew.repalamod.client.golem;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumScreen;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.golem.GolemMetal;
import net.mew.repalamod.content.golem.GuardianBoxEntity;
import net.mew.repalamod.content.golem.GuardianBoxMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/** Three golems, their kibbles, the metal to make and what they made. */
public class GuardianBoxScreen extends PaladiumScreen<GuardianBoxMenu> {
    private static final int[][] METALS = {{258, 66}, {303, 66}, {258, 94}, {303, 94}};
    private static final int METAL_W = 42, METAL_H = 24, BACK = 14;

    public GuardianBoxScreen(GuardianBoxMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GuardianBoxMenu.WIDTH, GuardianBoxMenu.HEIGHT);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        GolemArt.sprite(g, "box", x, y, imageWidth, imageHeight);
        GolemArt.title(g, title, x + 211, y + 18, 190);
        PaladiumGui.closeButton(g, closeX(), closeY(), overClose(mouseX, mouseY));
        renderMachine(g, x, y, mouseX, mouseY);
    }

    @Override
    protected void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        for (int i = 0; i < GuardianBoxEntity.GOLEMS; i++) {
            if (menu.slots.get(i).hasItem()) GolemArt.button(g, "box/close", x + GuardianBoxMenu.GOLEM_X[i] + 1, y + 61, BACK, BACK, mouseX, mouseY);
        }
        for (int i = GuardianBoxEntity.FOOD; i < GuardianBoxEntity.SLOTS; i++) {
            GolemArt.sprite(g, i < GuardianBoxEntity.OUTPUT ? "box/slot_food" : "box/slot", x + menu.slots.get(i).x - 1, y + menu.slots.get(i).y - 1, 18, 18);
        }
        PaladiumGui.label(g, Component.translatable("golem.repalamod.box.food"), x + 77, y + 128, GolemArt.PALE);
        PaladiumGui.label(g, Component.translatable("golem.repalamod.box.made"), x + 77, y + 161, GolemArt.PALE);
        int now = menu.best() < 0 ? -1 : Math.min(menu.best(), menu.choice());
        for (int i = 0; i < METALS.length; i++) {
            boolean may = i <= menu.best(), over = may && PaladiumGui.inside(mouseX, mouseY, x + METALS[i][0], y + METALS[i][1], METAL_W, METAL_H);
            if (!may) g.setColor(0.45F, 0.45F, 0.45F, 1);
            GolemArt.sprite(g, "box/" + GolemMetal.VALUES[i].id() + (over || i == now ? "_hover" : ""), x + METALS[i][0], y + METALS[i][1], METAL_W, METAL_H);
            g.setColor(1, 1, 1, 1);
            if (i == now) PaladiumGui.outline(g, x + METALS[i][0], y + METALS[i][1], METAL_W, METAL_H, GolemArt.GOLD);
        }
        int left = (menu.delay() + 19) / 20;
        PaladiumGui.label(g, Component.translatable("golem.repalamod.box.next", String.format("%d:%02d", left / 60, left % 60)), x + 77, y + 198, PaladiumGui.WHITE);
        PaladiumWidgets.bar(g, x + 77, y + 206, 98, 3, 1 - menu.delay() / (float) GuardianBoxEntity.DELAY);
    }

    @Override
    protected void renderHover(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        for (int i = 0; i < METALS.length; i++) {
            if (PaladiumGui.inside(mouseX, mouseY, x + METALS[i][0], y + METALS[i][1], METAL_W, METAL_H)) g.renderTooltip(font, i <= menu.best() ? GolemMetal.VALUES[i].made().getHoverName() : Component.translatable("golem.repalamod.box.weak"), mouseX, mouseY);
        }
        for (int i = 0; i < GuardianBoxEntity.GOLEMS; i++) {
            if (!menu.slots.get(i).hasItem() && menu.getCarried().isEmpty() && PaladiumGui.inside(mouseX, mouseY, x + GuardianBoxMenu.GOLEM_X[i] - 9, y + 77, 35, 36)) g.renderTooltip(font, Component.translatable("golem.repalamod.box.golem"), mouseX, mouseY);
        }
    }

    @Override
    protected int closeX() {
        return leftPos + 327;
    }

    @Override
    protected int closeY() {
        return topPos + 12;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int i = 0; i < METALS.length; i++) if (i <= menu.best() && PaladiumGui.inside(mouseX, mouseY, leftPos + METALS[i][0], topPos + METALS[i][1], METAL_W, METAL_H)) return send(i);
            for (int i = 0; i < GuardianBoxEntity.GOLEMS; i++) {
                if (menu.slots.get(i).hasItem() && PaladiumGui.inside(mouseX, mouseY, leftPos + GuardianBoxMenu.GOLEM_X[i] + 1, topPos + 61, BACK, BACK)) return send(GuardianBoxMenu.BACK + i);
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean send(int button) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        return true;
    }
}
