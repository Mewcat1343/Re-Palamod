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

/** A geode between the two jaws of a vise, and the button that tightens it. */
public class GeodeCrackerScreen extends PaladiumScreen<GeodeCrackerMenu> {
    private static final int MIDDLE = GeodeCrackerMenu.SLOT_X + 8, BUTTON_X = 53, BUTTON_Y = 116, BUTTON_W = 120, BUTTON_H = 18, OPEN = 58, SHUT = 10;

    public GeodeCrackerScreen(GeodeCrackerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GeodeCrackerMenu.WIDTH, GeodeCrackerMenu.HEIGHT);
    }

    @Override
    protected void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        float progress = menu.progress();
        String hint = progress >= 0 ? "working" : menu.ready() ? "ready" : menu.geode().isEmpty() ? "empty" : "open";
        Component text = Component.translatable("geode.repalamod.cracker." + hint);
        PaladiumWidgets.small(g, text, x + MIDDLE - font.width(text) * 0.375F, y + 38, 0.75F, PaladiumGui.WHITE);
        g.fill(x + 21, y + 50, x + 205, y + 108, PaladiumGui.PANEL);
        PaladiumGui.outline(g, x + 21, y + 50, 184, 58, PaladiumGui.EDGE);
        // the jaws come by blows, and shake the whole when they bite
        float close = progress < 0 ? 0 : Math.min(1, (float) (Math.floor(progress * 4) + Math.min(1, progress * 4 % 1 * 3)) / 4);
        int gap = Math.round(OPEN + (SHUT - OPEN) * close), shake = progress > 0 && progress * 4 % 1 < 0.35F ? (menu.hashCode() + (int) (progress * 100)) % 3 - 1 : 0;
        g.enableScissor(x + 22, y + 51, x + 204, y + 107);
        PaladiumGui.sprite(g, "cave/vise_left", x + MIDDLE - gap - 108, y + 57 + shake, 108, 44);
        PaladiumGui.sprite(g, "cave/vise_right", x + MIDDLE + gap, y + 57 + shake, 108, 44);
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
