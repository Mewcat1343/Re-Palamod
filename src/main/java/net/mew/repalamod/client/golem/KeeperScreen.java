package net.mew.repalamod.client.golem;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumScreen;
import net.mew.repalamod.content.golem.KeeperMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class KeeperScreen extends PaladiumScreen<KeeperMenu> {
    public KeeperScreen(KeeperMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, KeeperMenu.WIDTH, KeeperMenu.HEIGHT);
    }

    @Override
    protected void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        PaladiumGui.label(g, Component.translatable("golem.repalamod.souls"), x + KeeperMenu.X, y + KeeperMenu.STONES_Y - 10, PaladiumGui.MUTED);
        PaladiumGui.label(g, playerInventoryTitle, x + KeeperMenu.X, y + 76, PaladiumGui.MUTED);
    }
}
