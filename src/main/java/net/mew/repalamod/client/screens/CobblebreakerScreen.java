package net.mew.repalamod.client.screens;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumScreen;
import net.mew.repalamod.content.bedrock.BedrockContent;
import net.mew.repalamod.content.machine.CobblebreakerBlockEntity;
import net.mew.repalamod.content.machine.CobblebreakerMenu;
import net.mew.repalamod.profile.Profiles;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class CobblebreakerScreen extends PaladiumScreen<CobblebreakerMenu> {
    public CobblebreakerScreen(CobblebreakerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, CobblebreakerMenu.WIDTH, CobblebreakerMenu.HEIGHT);
    }

    @Override
    protected void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        PaladiumGui.progressDown(g, "arrow_down", x + CobblebreakerMenu.INPUT_X - 1, y + 71, 18, 21, menu.progress());
        for (int i = 0; i < CobblebreakerBlockEntity.PARTICLES.size(); i++) {
            ItemStack particle = BedrockContent.of(Profiles.current(), new ItemStack(CobblebreakerBlockEntity.PARTICLES.get(i).get()));
            g.renderItem(particle, x + CobblebreakerMenu.OUTPUT_X + i * 18, y + CobblebreakerMenu.OUTPUT_Y - 18);
        }
    }

    @Override
    protected String hint(Slot slot) {
        return slot.index == CobblebreakerBlockEntity.UPGRADE ? "slot_cobblebreaker_upgrade" : null;
    }
}
