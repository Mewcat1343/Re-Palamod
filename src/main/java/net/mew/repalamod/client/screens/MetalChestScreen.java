package net.mew.repalamod.client.screens;

import net.mew.repalamod.client.gui.PaladiumScreen;
import net.mew.repalamod.content.chest.MetalChestMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class MetalChestScreen extends PaladiumScreen<MetalChestMenu> {
    public MetalChestScreen(MetalChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, menu.layout().width, menu.layout().height);
    }

    @Override
    protected void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY) {}
}
