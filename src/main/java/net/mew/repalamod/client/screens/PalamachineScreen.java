package net.mew.repalamod.client.screens;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumScreen;
import net.mew.repalamod.content.machine.PalamachineBlockEntity;
import net.mew.repalamod.content.machine.PalamachineMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class PalamachineScreen extends PaladiumScreen<PalamachineMenu> {
    /** Inside of the red case in the middle. */
    private static final int RESULT = 0xFF261913;

    public PalamachineScreen(PalamachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, PalamachineMenu.WIDTH, PalamachineMenu.HEIGHT);
    }

    @Override
    protected void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int corner = PalamachineMenu.CIRCLE / 2;
        PaladiumGui.progressDown(g, "circle", x + PalamachineMenu.CENTER_X - corner, y + PalamachineMenu.CENTER_Y - corner,
                PalamachineMenu.CIRCLE, PalamachineMenu.CIRCLE, menu.progress());
    }

    @Override
    protected void renderSlot(GuiGraphics g, Slot slot, int x, int y) {
        if (slot.index == PalamachineBlockEntity.OUTPUT) PaladiumGui.slot(g, x, y, PaladiumGui.RED, RESULT);
        else super.renderSlot(g, slot, x, y);
    }
}
