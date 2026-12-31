package net.mew.repalamod.client.screens;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumScreen;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.machine.DrawbridgeBlockEntity;
import net.mew.repalamod.content.machine.DrawbridgeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/** The seven blocks of the bridge, and the arrows that turn it, as on Paladium. */
public class DrawbridgeScreen extends PaladiumScreen<DrawbridgeMenu> {
    private static final int ARROW = 14, CENTER_X = DrawbridgeMenu.WIDTH / 2, CENTER_Y = 101, BUTTON = 46;

    public DrawbridgeScreen(DrawbridgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, DrawbridgeMenu.WIDTH, DrawbridgeMenu.HEIGHT);
    }

    /** Left, top, width and height of the button of a direction. The north is at the top. */
    private int[] place(Direction way) {
        int x = leftPos + CENTER_X - ARROW / 2, y = topPos + CENTER_Y - ARROW / 2, step = ARROW + 3;
        return switch (way) {
            case NORTH -> new int[] {x, y - step, ARROW, ARROW};
            case SOUTH -> new int[] {x, y + step, ARROW, ARROW};
            case WEST -> new int[] {x - step, y, ARROW, ARROW};
            case EAST -> new int[] {x + step, y, ARROW, ARROW};
            case UP -> new int[] {leftPos + 26, y - 1, BUTTON, ARROW + 2};
            case DOWN -> new int[] {leftPos + DrawbridgeMenu.WIDTH - 26 - BUTTON, y - 1, BUTTON, ARROW + 2};
        };
    }

    @Override
    protected void renderMachine(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        for (int i = 0; i < DrawbridgeBlockEntity.LENGTH; i++) {
            int left = x + DrawbridgeMenu.SLOTS_X + 1 + i * DrawbridgeMenu.STEP;
            g.fill(left, y + DrawbridgeMenu.SLOTS_Y + 19, left + 18, y + DrawbridgeMenu.SLOTS_Y + 22, i < menu.extended() ? PaladiumGui.RED : PaladiumGui.EDGE);
        }
        for (Direction way : Direction.values()) {
            int[] at = place(way);
            boolean over = PaladiumGui.inside(mouseX, mouseY, at[0], at[1], at[2], at[3]), chosen = menu.facing() == way;
            if (way.getAxis() == Direction.Axis.Y) {
                PaladiumWidgets.button(g, Component.translatable("gui.repalamod.drawbridge." + way.getName()), at[0], at[1], at[2], at[3], mouseX, mouseY, true, chosen ? PaladiumWidgets.Look.RED : PaladiumWidgets.Look.GRAY);
                continue;
            }
            String name = "drawbridge/arrow_" + switch (way) {
                case NORTH -> "up";
                case SOUTH -> "down";
                case WEST -> "left";
                default -> "right";
            };
            if (chosen) PaladiumGui.tinted(g, name + "_hover", at[0], at[1], ARROW, ARROW, PaladiumGui.RED);
            else PaladiumGui.sprite(g, over ? name + "_hover" : name, at[0], at[1], ARROW, ARROW);
        }
        PaladiumGui.sprite(g, "drawbridge/middle", x + CENTER_X - ARROW / 2, y + CENTER_Y - ARROW / 2, ARROW, ARROW);
        PaladiumGui.centeredLabel(g, Component.translatable("gui.repalamod.drawbridge.way." + menu.facing().getName()), x + CENTER_X, y + CENTER_Y - 3, PaladiumGui.WHITE);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Direction way : Direction.values()) {
            int[] at = place(way);
            if (button != 0 || !PaladiumGui.inside(mouseX, mouseY, at[0], at[1], at[2], at[3])) continue;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, way.get3DDataValue());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
