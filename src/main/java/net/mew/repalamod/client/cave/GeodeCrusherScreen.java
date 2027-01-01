package net.mew.repalamod.client.cave;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumScreen;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.cave.GeodeCrusherEntity;
import net.mew.repalamod.content.cave.GeodeCrusherMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The geodes that wait, the press, what comes out, the fuel and the three modules. */
public class GeodeCrusherScreen extends PaladiumScreen<GeodeCrusherMenu> {
    private static final int PRESS_X = 126, PRESS_Y = 62, PRESS_W = 54, PRESS_H = 84;

    private final GeodeBreaking breaking = new GeodeBreaking();

    public GeodeCrusherScreen(GeodeCrusherMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GeodeCrusherMenu.WIDTH, GeodeCrusherMenu.HEIGHT);
    }

    /** The one that is being opened. */
    private ItemStack geode() {
        for (int i = 0; i < GeodeCrusherEntity.INPUTS; i++) if (menu.slots.get(i).hasItem()) return menu.slots.get(i).getItem();
        return ItemStack.EMPTY;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        breaking.tick(menu.progress(), geode());
    }

    private static Component text(String key, Object... values) {
        return Component.translatable("geode.repalamod.crusher." + key, values);
    }

    private static void header(GuiGraphics g, Component name, String count, int x, int y, int w) {
        g.fill(x, y, x + w, y + 11, PaladiumGui.EDGE);
        PaladiumWidgets.small(g, name, x + 4, y + 2.5F, 0.75F, PaladiumGui.WHITE);
        if (!count.isEmpty()) PaladiumWidgets.small(g, Component.literal(count), x + w - 4 - net.minecraft.client.Minecraft.getInstance().font.width(count) * 0.75F, y + 2.5F, 0.75F, PaladiumGui.WHITE);
    }

    private int filled(int from, int to) {
        int count = 0;
        for (int i = from; i < to; i++) if (menu.slots.get(i).hasItem()) count++;
        return count;
    }

    @Override
    protected void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        header(g, text("geodes"), filled(0, GeodeCrusherEntity.INPUTS) + "/3", x + 21, y + 44, 98);
        header(g, text("press"), Math.round(menu.progress() * 100) + "%", x + 124, y + 44, 58);
        header(g, text("harvest"), "", x + 187, y + 44, 68);
        header(g, playerInventoryTitle, "", x + 260, y + 44, 163);
        header(g, text("fuel"), Math.round(menu.fuel() * 100) + "%", x + 21, y + 102, 98);
        header(g, text("modules"), filled(GeodeCrusherEntity.MODULE, GeodeCrusherEntity.SLOTS) + "/3", x + 21, y + 158, 234);
        header(g, text("output"), "", x + 260, y + 158, 163);
        PaladiumWidgets.smallLines(g, text("left", menu.geodes()), x + 54, y + 121, 64, 0.7F, 2, PaladiumGui.MUTED);
        press(g, x + PRESS_X, y + PRESS_Y);
        for (int i = 0; i < 3; i++) PaladiumWidgets.smallLines(g, text("module." + i), x + 52 + i * 78, y + 177, 48, 0.6F, 4, PaladiumGui.MUTED);
        PaladiumWidgets.small(g, text("pace", String.format(java.util.Locale.ROOT, "%.1f", menu.time() / 20F)), x + 264, y + 176, 0.75F, PaladiumGui.WHITE);
        PaladiumWidgets.small(g, text("bonus", menu.slots.get(GeodeCrusherEntity.MODULE + 2).hasItem() ? 10 : 0), x + 264, y + 190, 0.75F, PaladiumGui.WHITE);
    }

    /** The two halves of the press hold the geode while it breaks. */
    private void press(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + PRESS_W, y + PRESS_H, PaladiumGui.PANEL);
        PaladiumGui.outline(g, x, y, PRESS_W, PRESS_H, PaladiumGui.EDGE);
        float partialTick = minecraft.getFrameTime();
        int gap = Math.round(24 - 17 * breaking.closed(partialTick)), middle = y + PRESS_H / 2;
        g.enableScissor(x + 1, y + 1, x + PRESS_W - 1, y + PRESS_H - 1);
        PaladiumGui.sprite(g, "cave/press_top", x + 4, middle - gap - 41, 46, 41);
        PaladiumGui.sprite(g, "cave/press_bottom", x + 4, middle + gap, 46, 41);
        breaking.render(g, geode(), x + PRESS_W / 2, middle, partialTick);
        g.disableScissor();
    }

    @Override
    protected void renderSlot(GuiGraphics g, Slot slot, int x, int y) {
        int output = slot.index - GeodeCrusherEntity.OUTPUT;
        boolean locked = output >= 0 && output < GeodeCrusherEntity.OUTPUTS && menu.locked(output);
        if (locked) PaladiumGui.slot(g, x, y, PaladiumGui.DIM, PaladiumGui.PANEL);
        else super.renderSlot(g, slot, x, y);
    }

    @Override
    protected void renderHover(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        if (!menu.getCarried().isEmpty()) return;
        for (int i = 0; i < GeodeCrusherEntity.SLOTS; i++) {
            Slot slot = menu.slots.get(i);
            if (slot.hasItem() || !PaladiumGui.inside(mouseX, mouseY, x + slot.x, y + slot.y, 16, 16)) continue;
            int output = i - GeodeCrusherEntity.OUTPUT;
            Component tip = i < GeodeCrusherEntity.INPUTS ? text("tip.geode") : i == GeodeCrusherEntity.FUEL ? text("tip.fuel") : i >= GeodeCrusherEntity.MODULE ? GeodeCrusherEntity.MODULES.get(i - GeodeCrusherEntity.MODULE).get().getDescription()
                    : menu.locked(output) ? text("tip.locked") : null;
            if (tip != null) g.renderTooltip(font, tip, mouseX, mouseY);
        }
    }
}
