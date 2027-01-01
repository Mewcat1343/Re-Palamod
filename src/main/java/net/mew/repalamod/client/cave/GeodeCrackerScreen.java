package net.mew.repalamod.client.cave;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumScreen;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.cave.GeodeCrackerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** A geode between the two jaws of a vise, and the button that tightens it. */
public class GeodeCrackerScreen extends PaladiumScreen<GeodeCrackerMenu> {
    private static final int MIDDLE = GeodeCrackerMenu.SLOT_X + 8, BUTTON_X = 53, BUTTON_Y = 116, BUTTON_W = 120, BUTTON_H = 18, OPEN = 58, SHUT = 7;

    private final GeodeBreaking breaking = new GeodeBreaking();

    public GeodeCrackerScreen(GeodeCrackerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GeodeCrackerMenu.WIDTH, GeodeCrackerMenu.HEIGHT);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        breaking.tick(menu.progress(), menu.geode());
    }

    @Override
    protected void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        float progress = menu.progress();
        String hint = progress >= 0 ? "working" : menu.ready() ? "ready" : menu.geode().isEmpty() ? "empty" : "open";
        Component text = Component.translatable("geode.repalamod.cracker." + hint);
        PaladiumWidgets.small(g, text, x + MIDDLE - font.width(text) * 0.375F, y + 38, 0.75F, PaladiumGui.WHITE);
        g.fill(x + 21, y + 50, x + 205, y + 108, PaladiumGui.PANEL);
        PaladiumGui.outline(g, x + 21, y + 50, 184, 58, PaladiumGui.EDGE);
        float partialTick = minecraft.getFrameTime();
        int gap = Math.round(OPEN + (SHUT - OPEN) * breaking.closed(partialTick));
        if (progress >= 0) PaladiumGui.slot(g, x + GeodeCrackerMenu.SLOT_X - 1, y + GeodeCrackerMenu.SLOT_Y - 1);
        g.enableScissor(x + 22, y + 51, x + 204, y + 107);
        PaladiumGui.sprite(g, "cave/vise_left", x + MIDDLE - gap - 108, y + 57, 108, 44);
        PaladiumGui.sprite(g, "cave/vise_right", x + MIDDLE + gap, y + 57, 108, 44);
        breaking.render(g, progress >= 0 ? menu.geode() : ItemStack.EMPTY, x + MIDDLE, y + GeodeCrackerMenu.SLOT_Y + 8, partialTick);
        g.disableScissor();
        PaladiumWidgets.button(g, Component.translatable("geode.repalamod.cracker.press"), x + BUTTON_X, y + BUTTON_Y, BUTTON_W, BUTTON_H, mouseX, mouseY, menu.ready());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && menu.ready() && PaladiumGui.inside(mouseX, mouseY, leftPos + BUTTON_X, topPos + BUTTON_Y, BUTTON_W, BUTTON_H)) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
