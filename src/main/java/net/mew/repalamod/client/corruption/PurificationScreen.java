package net.mew.repalamod.client.corruption;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumScreen;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.corruption.CorruptedZones;
import net.mew.repalamod.content.corruption.PurificationMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** Where the purifite goes, and how the fight against the land around is going. */
public class PurificationScreen extends PaladiumScreen<PurificationMenu> {
    private static final int[] COLORS = {0xFFC46BFF, 0xFF7FD8FF, 0xFF37D45A};
    private static final int BAR_X = 21, BAR_Y = 70, BAR_W = 184;

    public PurificationScreen(PurificationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, PurificationMenu.WIDTH, PurificationMenu.HEIGHT);
    }

    @Override
    protected void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        g.fill(x + 21, y + 36, x + 205, y + 64, PaladiumGui.PANEL);
        if (menu.radius() < 0) {
            PaladiumWidgets.smallLines(g, Component.translatable("corruption.repalamod.table.none"), x + 27, y + 43, 172, 0.8F, 2, PaladiumGui.MUTED);
            return;
        }
        int fight = menu.fight();
        g.drawString(font, Component.translatable("corruption.repalamod.table.state." + fight), x + 27, y + 40, COLORS[fight], false);
        PaladiumWidgets.small(g, Component.translatable("corruption.repalamod.table.land", menu.radius(), Component.translatable("corruption.repalamod.pace." + menu.pace())), x + 27, y + 53, 0.75F, PaladiumGui.WHITE);
        // the mark is where the land starts to go back
        int all = Math.max(CorruptedZones.PUSH * 2, menu.purity()), part = Mth.clamp(BAR_W * menu.purity() / all, 0, BAR_W), mark = BAR_W * CorruptedZones.PUSH / all;
        g.fill(x + BAR_X, y + BAR_Y, x + BAR_X + BAR_W, y + BAR_Y + 10, PaladiumGui.SLOT);
        g.fill(x + BAR_X, y + BAR_Y, x + BAR_X + part, y + BAR_Y + 10, COLORS[Math.max(1, fight)]);
        g.fill(x + BAR_X + mark - 1, y + BAR_Y - 2, x + BAR_X + mark + 1, y + BAR_Y + 12, PaladiumGui.WHITE);
        PaladiumGui.outline(g, x + BAR_X, y + BAR_Y, BAR_W, 10, PaladiumGui.EDGE);
    }

    @Override
    protected void renderHover(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        if (menu.radius() >= 0 && PaladiumGui.inside(mouseX, mouseY, x + BAR_X, y + BAR_Y, BAR_W, 10)) g.renderTooltip(font, font.split(Component.translatable("corruption.repalamod.table.purity", menu.purity(), CorruptedZones.PUSH), 180), mouseX, mouseY);
        if (!menu.slots.get(0).hasItem() && menu.getCarried().isEmpty() && PaladiumGui.inside(mouseX, mouseY, x + 86, y + 91, 54, 18)) g.renderTooltip(font, Component.translatable("corruption.repalamod.table.slot"), mouseX, mouseY);
    }
}
