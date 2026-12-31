package net.mew.repalamod.client.screens;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumScreen;
import net.mew.repalamod.content.machine.CrusherBlockEntity;
import net.mew.repalamod.content.machine.CrusherBlockEntity.Line;
import net.mew.repalamod.content.machine.CrusherMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Coal on the left, then one line per fruit: a click chooses which metal comes out. */
public class CrusherScreen extends PaladiumScreen<CrusherMenu> {
    private static final int TOP = 39, FUEL_WIDTH = 46, FUEL_LINE = 14;

    public CrusherScreen(CrusherMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, CrusherMenu.WIDTH, CrusherMenu.HEIGHT);
    }

    @Override
    protected void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        g.fill(x + 19, y + TOP, x + 19 + FUEL_WIDTH, y + 136, PaladiumGui.SLOT);
        g.fill(x + 69, y + TOP, x + 230, y + 136, PaladiumGui.SLOT);
        PaladiumGui.centeredLabel(g, Component.translatable("gui.repalamod.crusher.fuel"), x + 19 + FUEL_WIDTH / 2.0F, y + TOP + 5, PaladiumGui.WHITE);
        PaladiumGui.centeredLabel(g, Component.translatable("gui.repalamod.crusher.choose"), x + 149, y + TOP + 5, PaladiumGui.WHITE);
        for (Line line : Line.VALUES) {
            fuelLine(g, line, x + 23, y + 51 + line.ordinal() * FUEL_LINE);
            fruitLine(g, line, x + CrusherMenu.LINES_X, lineY(line), mouseX, mouseY);
        }
        PaladiumGui.levelUp(g, "heat", x + CrusherMenu.INPUT_X, y + 104, 16, 16, menu.working() ? 1.0F : 0.0F, PaladiumGui.ORANGE);
    }

    private int lineY(Line line) {
        return topPos + CrusherMenu.LINES_Y + line.ordinal() * CrusherMenu.LINE_HEIGHT;
    }

    private void fuelLine(GuiGraphics g, Line line, int x, int y) {
        item(g, line.coal.get().getDefaultInstance(), x, y, 0.75F);
        int fuel = menu.fuel(line.ordinal());
        g.drawString(font, "x" + fuel, x + 15, y + 3, fuel > 0 ? PaladiumGui.WHITE : PaladiumGui.MUTED, false);
    }

    private void fruitLine(GuiGraphics g, Line line, int x, int y, int mouseX, int mouseY) {
        boolean chosen = menu.choice() == line.ordinal(), hovered = overLine(line, mouseX, mouseY);
        int height = CrusherMenu.LINE_HEIGHT - 2;
        g.fill(x, y, x + CrusherMenu.LINE_WIDTH, y + height, hovered ? PaladiumGui.EDGE : PaladiumGui.BACKGROUND);
        PaladiumGui.outline(g, x, y, CrusherMenu.LINE_WIDTH, height, chosen ? PaladiumGui.RED : PaladiumGui.EDGE);
        item(g, line.fruit.get().getDefaultInstance(), x + 2, y + 2, 0.875F);
        int left = x + 20, right = x + 72, bar = y + height / 2 - 3;
        g.fill(left, bar, right, bar + 6, PaladiumGui.SLOT);
        g.fill(left, bar, left + Math.round((right - left) * menu.progress(line.ordinal())), bar + 6, line.color);
        PaladiumGui.outline(g, left - 1, bar - 1, right - left + 2, 8, PaladiumGui.EDGE);
        ItemStack result = new ItemStack(line.result.get(), Math.max(1, menu.stock(line.ordinal())));
        g.renderItem(result, x + 77, y + 1);
        if (menu.stock(line.ordinal()) > 0) g.renderItemDecorations(font, result, x + 77, y + 1, String.valueOf(menu.stock(line.ordinal())));
    }

    private static void item(GuiGraphics g, ItemStack stack, int x, int y, float scale) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }

    private boolean overLine(Line line, double mouseX, double mouseY) {
        return PaladiumGui.inside(mouseX, mouseY, leftPos + CrusherMenu.LINES_X, lineY(line), CrusherMenu.LINE_WIDTH, CrusherMenu.LINE_HEIGHT - 2);
    }

    @Override
    protected String hint(Slot slot) {
        return slot.index == CrusherBlockEntity.FUEL ? "slot_coal" : null;
    }

    @Override
    protected void renderHover(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        for (Line line : Line.VALUES) {
            int i = line.ordinal();
            if (overLine(line, mouseX, mouseY)) {
                g.renderComponentTooltip(font, List.of(line.result.get().getDescription(),
                        Component.translatable("gui.repalamod.crusher.progress", menu.fruits(i), CrusherBlockEntity.FRUITS, line.fruit.get().getDescription()).withStyle(style -> style.withColor(PaladiumGui.MUTED)),
                        Component.translatable("gui.repalamod.crusher.needs", line.coal.get().getDescription()).withStyle(style -> style.withColor(PaladiumGui.MUTED))), mouseX, mouseY);
            } else if (PaladiumGui.inside(mouseX, mouseY, x + 19, y + 50 + i * FUEL_LINE, FUEL_WIDTH, FUEL_LINE)) {
                g.renderComponentTooltip(font, List.of(line.coal.get().getDescription(),
                        Component.translatable("gui.repalamod.crusher.left", menu.fuel(i), line.fruit.get().getDescription()).withStyle(style -> style.withColor(PaladiumGui.MUTED))), mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Line line : Line.VALUES) {
            if (button != 0 || !overLine(line, mouseX, mouseY)) continue;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, line.ordinal());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
