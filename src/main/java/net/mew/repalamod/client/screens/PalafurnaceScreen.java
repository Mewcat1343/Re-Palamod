package net.mew.repalamod.client.screens;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumScreen;
import net.mew.repalamod.content.furnace.PalafurnaceBlockEntity;
import net.mew.repalamod.content.furnace.PalafurnaceLayout;
import net.mew.repalamod.content.furnace.PalafurnaceMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.Locale;

public class PalafurnaceScreen extends PaladiumScreen<PalafurnaceMenu> {
    public PalafurnaceScreen(PalafurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, PalafurnaceLayout.WIDTH, PalafurnaceLayout.HEIGHT);
    }

    @Override
    protected void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        PaladiumGui.levelUp(g, "heat", x + PalafurnaceLayout.FLAME_X, y + PalafurnaceLayout.FLAME_Y, PalafurnaceLayout.FLAME_SIZE, PalafurnaceLayout.FLAME_SIZE, menu.litFraction(), PaladiumGui.ORANGE);
        PaladiumGui.progressRight(g, "arrow_right", x + PalafurnaceLayout.ARROW_X, y + PalafurnaceLayout.ARROW_Y, PalafurnaceLayout.ARROW_W, PalafurnaceLayout.ARROW_H, menu.progressFraction());
    }

    @Override
    protected String hint(Slot slot) {
        return slot.index == PalafurnaceBlockEntity.SLOT_UPGRADE ? "slot_furnace_upgrade" : null;
    }

    @Override
    protected void renderHover(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        if (PaladiumGui.inside(mouseX, mouseY, x + PalafurnaceLayout.ARROW_X, y + PalafurnaceLayout.ARROW_Y, PalafurnaceLayout.ARROW_W, PalafurnaceLayout.ARROW_H)) {
            g.renderTooltip(font, Component.translatable("gui.repalamod.palafurnace.speed", String.format(Locale.ROOT, "%.2f", menu.speed())), mouseX, mouseY);
        }
    }
}
