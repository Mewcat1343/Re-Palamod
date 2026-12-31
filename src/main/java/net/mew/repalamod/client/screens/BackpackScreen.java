package net.mew.repalamod.client.screens;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumScreen;
import net.mew.repalamod.content.backpack.BackpackLayout;
import net.mew.repalamod.content.backpack.BackpackMenus;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Same window as the machines. The slots kept for the rings have the colour of the backpack. */
public class BackpackScreen extends PaladiumScreen<BackpackMenus> {
    private final BackpackLayout layout;
    private final int edge, inside;

    public BackpackScreen(BackpackMenus menu, Inventory inventory, Component title) {
        super(menu, inventory, title, menu.layout().width, menu.layout().height);
        layout = menu.layout();
        edge = 0xFF000000 | menu.color();
        inside = FastColor.ARGB32.multiply(edge, 0xFF404040);
    }

    @Override
    protected void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY) {}

    @Override
    protected void renderSlot(GuiGraphics g, Slot slot, int x, int y) {
        if (slot.index >= layout.storage && slot.index < layout.storage + layout.ringCount) PaladiumGui.slot(g, x, y, edge, inside);
        else super.renderSlot(g, slot, x, y);
    }
}
