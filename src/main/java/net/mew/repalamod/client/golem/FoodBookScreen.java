package net.mew.repalamod.client.golem;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.client.hub.HubScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** The recipes of Grand'Ma Dhubrud, who never says things quite plainly. */
public class FoodBookScreen extends HubScreen {
    private static final int W = 340, H = 250, PAGES = 7, TEXT_X = 107, TEXT_W = 134, TEXT_Y = 104, TEXT_H = 108, ARROW_Y = 150;
    private static int page;

    public FoodBookScreen() {
        super(null, W, H);
    }

    @Override
    public Component getTitle() {
        return Component.translatable("golem.repalamod.book");
    }

    @Override
    protected int closeX() {
        return 278;
    }

    @Override
    protected int closeY() {
        return 13;
    }

    @Override
    protected void frame(GuiGraphics g, int x, int y) {
        GolemArt.sprite(g, "book/page", x, y, W, H);
        GolemArt.title(g, getTitle(), x + 170, y + 20, 180);
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        Component head = Component.translatable("golem.repalamod.book." + (page + 1) + ".title"), text = Component.translatable("golem.repalamod.book." + (page + 1));
        float w = Math.min(130, PaladiumGui.labelWidth(head));
        PaladiumWidgets.fitted(g, head, x + 173 - w / 2, y + 79, 130, GolemArt.INK);
        float scale = 0.8F;
        while (scale > 0.5F && font.split(text, Math.round(TEXT_W / scale)).size() * 10 * scale > TEXT_H) scale -= 0.05F;
        PaladiumWidgets.smallLines(g, text, x + TEXT_X, y + TEXT_Y, TEXT_W, scale, 99, GolemArt.INK);
        if (page > 0) GolemArt.button(g, "book/left", x + 77, y + ARROW_Y, 18, 18, mouseX, mouseY);
        if (page < PAGES - 1) GolemArt.button(g, "book/right", x + 251, y + ARROW_Y, 18, 18, mouseX, mouseY);
    }

    private static boolean turn(int by) {
        int next = Mth.clamp(page + by, 0, PAGES - 1);
        boolean turned = next != page;
        page = next;
        return turned;
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        if (PaladiumGui.inside(mouseX, mouseY, x + 77, y + ARROW_Y, 18, 18)) return turn(-1);
        return PaladiumGui.inside(mouseX, mouseY, x + 251, y + ARROW_Y, 18, 18) && turn(1);
    }

    @Override
    protected void wheel(double mouseX, double mouseY, int way) {
        turn(way);
    }
}
