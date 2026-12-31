package net.mew.repalamod.client.golem;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.hub.HubScreen;
import net.mew.repalamod.content.golem.GolemEntity;
import net.mew.repalamod.content.golem.Golems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** A stone window without items, about a golem in sight. It closes with it. */
abstract class GolemWindow extends HubScreen {
    static final int W = 420;
    private static final int BACK_W = 27, BACK_H = 21;
    protected final GolemEntity golem;
    private final int center;
    private final String title;

    GolemWindow(GolemEntity golem, String title, int height, int center) {
        super(null, W, height);
        this.golem = golem;
        this.title = title;
        this.center = center;
    }

    @Override
    public Component getTitle() {
        return Component.translatable(title);
    }

    protected void title(GuiGraphics g, int x, int y) {
        GolemArt.title(g, getTitle(), x + center, y + 18, 190);
    }

    @Override
    protected int closeX() {
        return center + 116;
    }

    @Override
    protected int closeY() {
        return 12;
    }

    @Override
    public void tick() {
        if (!golem.isAlive() || golem.distanceToSqr(minecraft.player) > 100) onClose();
    }

    /** Back to the profile of the golem. */
    protected boolean back(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        return GolemArt.button(g, "nav/inventory", x + center - BACK_W / 2, y + windowHeight - 25, BACK_W, BACK_H, mouseX, mouseY);
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        if (!PaladiumGui.inside(mouseX, mouseY, x + center - BACK_W / 2, y + windowHeight - 25, BACK_W, BACK_H)) return false;
        GolemArt.ask(Golems.Action.PROFILE, golem.getId(), 0, 0);
        return true;
    }
}
