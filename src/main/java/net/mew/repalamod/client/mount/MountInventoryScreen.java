package net.mew.repalamod.client.mount;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumScreen;
import net.mew.repalamod.content.mount.MountMenu;
import net.mew.repalamod.content.mount.Mounts;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The bags of a mount: the places of the next levels are only drawn. */
public class MountInventoryScreen extends PaladiumScreen<MountMenu> {
    public MountInventoryScreen(MountMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, MountMenu.WIDTH, MountMenu.HEIGHT);
    }

    @Override
    protected void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int most = MountClient.mount == null ? Mounts.SLOTS : MountClient.mount.kind.slots;
        PaladiumGui.label(g, Component.translatable("mount.repalamod.bags", menu.bags, most), x + MountMenu.BAGS_X, y + MountMenu.BAGS_Y - 10, PaladiumGui.MUTED);
        for (int i = menu.bags; i < most; i++) PaladiumGui.slot(g, x + MountMenu.BAGS_X - 1 + i % 9 * 18, y + MountMenu.BAGS_Y - 1 + i / 9 * 18, 0xFF34343C, 0xFF1A191E);
        if (menu.horn) PaladiumGui.label(g, Component.translatable("mount.repalamod.horns"), x + MountMenu.HORN_X - 2, y + MountMenu.HORN_Y - 10, PaladiumGui.MUTED);
        PaladiumGui.label(g, playerInventoryTitle, x + MountMenu.BAGS_X, y + 137, PaladiumGui.MUTED);
        if (MountClient.mount != null) MountPictures.portrait(g, MountClient.mount.kind, "", x + 10, y + 148, 44);
    }
}
