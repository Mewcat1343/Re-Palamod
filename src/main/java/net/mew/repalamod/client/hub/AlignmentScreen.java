package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.Heads;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.alignment.Alignment;
import net.mew.repalamod.content.alignment.Alignments;
import net.mew.repalamod.content.alignment.Alignments.Line;
import net.mew.repalamod.content.alignment.Alignments.View;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** Order or Chaos: two doors before the choice, then the gauge of both sides, the land around and the best of them. */
public class AlignmentScreen extends HubScreen {
    private static final int W = 420, H = 236, HALF = 190, DOOR_Y = 44, DOOR_H = 174, LEFT = 16, WIDE = 388, GAUGE_Y = 42, MAP_Y = 75, CELL = 7, MAP_W = Alignments.MAP * CELL + 3, RIGHT = LEFT + MAP_W + 12, RIGHT_W = WIDE - MAP_W - 12;
    private static final int[] DEEP = {0xFF5E4016, 0xFF173F0E};
    @Nullable
    private static View view;
    private boolean sure;
    private float share = 0.5F;
    private long frame = System.currentTimeMillis();

    public AlignmentScreen() {
        super(Hub.Page.ALIGNMENT, W, H);
    }

    static void receive(View received) {
        view = received;
        if (net.minecraft.client.Minecraft.getInstance().screen instanceof AlignmentScreen screen && !received.message().getString().isEmpty()) screen.message = received.message();
    }

    @Override
    protected void init() {
        ask(Action.SHOW, "", 0, 0);
    }

    private static Component text(String key, Object... values) {
        return Component.translatable("alignment.repalamod." + key, values);
    }

    private static Component name(Alignment side) {
        return Component.translatable("alignment.repalamod." + side.id());
    }

    private static void nexus(GuiGraphics g, Alignment side, float x, float y, float scale) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.renderItem(new ItemStack((side == Alignment.ORDER ? ModBlocks.ORDER_NEXUS : ModBlocks.CHAOS_NEXUS).get()), -8, -8);
        g.pose().popPose();
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        if (view == null) return;
        if (view.side() < 0) doors(g, x, y, mouseX, mouseY);
        else land(g, x, y, mouseX, mouseY);
    }

    private static int doorX(int x, Alignment side) {
        return x + LEFT + side.ordinal() * (WIDE - HALF);
    }

    private void doors(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        for (Alignment side : Alignment.values()) {
            int left = doorX(x, side), top = y + DOOR_Y, middle = left + HALF / 2;
            g.fillGradient(left, top, left + HALF, top + DOOR_H, 0xFF141318, DEEP[side.ordinal()]);
            PaladiumGui.outline(g, left, top, HALF, DOOR_H, PaladiumGui.inside(mouseX, mouseY, left, top, HALF, DOOR_H) ? side.color : PaladiumGui.EDGE);
            PaladiumGui.centeredTitle(g, name(side), middle, top + 9, HALF - 20, side.color, 0x80000000);
            nexus(g, side, middle, top + 74, 5);
            PaladiumWidgets.smallLines(g, text(side.id() + ".info"), left + 12, top + 120, HALF - 24, 0.75F, 3, 0xFFD8D8DE);
            button(g, text("join"), left + 20, top + DOOR_H - 25, HALF - 40, 17, mouseX, mouseY, view.chooses());
        }
        if (!view.chooses()) PaladiumGui.centeredLabel(g, text("not_leader"), x + W / 2.0F, y + H - 14, PaladiumGui.MUTED);
    }

    private void land(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        Alignment side = Alignment.values()[view.side()];
        int order = view.held()[0], chaos = view.held()[1], left = x + LEFT, top = y + GAUGE_Y;
        long now = System.currentTimeMillis();
        float wanted = order + chaos == 0 ? 0.5F : Mth.clamp(order / (float) (order + chaos), 0.04F, 0.96F);
        share = Mth.lerp(1 - (float) Math.exp((frame - now) / 180.0), share, wanted);
        frame = now;

        // the gauge: gold from the left, green from the right
        for (Alignment each : Alignment.values()) {
            Component name = name(each), count = text("chunks", view.held()[each.ordinal()]);
            boolean first = each == Alignment.ORDER;
            PaladiumGui.label(g, name, first ? left : left + WIDE - PaladiumGui.labelWidth(name), top, each.color);
            float countW = font.width(count) * 0.75F;
            PaladiumWidgets.small(g, count, first ? left + PaladiumGui.labelWidth(name) + 7 : left + WIDE - PaladiumGui.labelWidth(name) - 7 - countW, top, 0.75F, PaladiumGui.WHITE);
        }
        int cut = left + 2 + Math.round((WIDE - 4) * share);
        g.fill(left, top + 10, left + WIDE, top + 24, PaladiumGui.EDGE);
        g.fill(left + 2, top + 12, cut, top + 22, Alignment.ORDER.color);
        g.fill(left + 2, top + 19, cut, top + 22, 0x40000000);
        g.fill(cut, top + 12, left + WIDE - 2, top + 22, Alignment.CHAOS.color);
        g.fill(cut, top + 19, left + WIDE - 2, top + 22, 0x40000000);
        g.fill(cut - 1, top + 9, cut + 1, top + 25, PaladiumGui.WHITE);

        int mapY = y + MAP_Y;
        g.fill(left, mapY, left + MAP_W, mapY + MAP_W, PaladiumGui.EDGE);
        for (int i = 0; i < view.land().length; i++) {
            int cellX = left + 2 + i % Alignments.MAP * CELL, cellY = mapY + 2 + i / Alignments.MAP * CELL, owner = view.land()[i];
            int color = owner == 0 ? PaladiumGui.SLOT : Alignment.values()[(owner - 1) % 2].color;
            g.fill(cellX, cellY, cellX + CELL - 1, cellY + CELL - 1, color);
            if (owner > 2) g.fill(cellX + 1, cellY + 1, cellX + CELL - 2, cellY + CELL - 2, DEEP[owner - 3]);
            if (i == view.land().length / 2) Heads.draw(g, minecraft.player.getGameProfile().getName(), cellX - 1, cellY - 1, CELL + 1);
        }
        PaladiumWidgets.small(g, text("map"), left, mapY + MAP_W + 4, 0.65F, PaladiumGui.MUTED);

        int right = x + RIGHT, half = RIGHT_W / 2;
        g.fillGradient(right, mapY, right + RIGHT_W, mapY + 52, 0xFF141318, DEEP[side.ordinal()]);
        PaladiumGui.outline(g, right, mapY, RIGHT_W, 52, side.color);
        nexus(g, side, right + 25, mapY + 27, 2.4F);
        PaladiumGui.title(g, name(side), right + 52, mapY + 7, 150, side.color, 0x80000000);
        PaladiumWidgets.small(g, text("captures", view.captures()), right + 52, mapY + 28, 0.75F, PaladiumGui.WHITE);
        boolean leads = order != chaos && (order > chaos) == (side == Alignment.ORDER);
        PaladiumWidgets.small(g, text(leads ? "bonus" : "no_bonus", Alignments.BONUS), right + 52, mapY + 39, 0.75F, leads ? 0xFF7CF5A4 : PaladiumGui.MUTED);

        PaladiumGui.label(g, text("best"), right, mapY + 60, PaladiumGui.WHITE);
        for (int i = 0; i < Math.min(5, view.best().size()); i++) {
            Line line = view.best().get(i);
            int row = mapY + 69 + i * 11;
            g.fill(right, row, right + RIGHT_W, row + 10, i % 2 == 0 ? 0xFF19181D : 0xFF222127);
            Heads.draw(g, line.name(), right + 3, row + 1, 8);
            PaladiumWidgets.small(g, Component.literal(line.name()), right + 16, row + 2, 0.75F, line.side() < 0 ? PaladiumGui.WHITE : Alignment.values()[line.side()].color);
            Component count = text("chunks", line.captures());
            PaladiumWidgets.small(g, count, right + RIGHT_W - 4 - font.width(count) * 0.75F, row + 2, 0.75F, PaladiumGui.WHITE);
        }
        if (view.best().isEmpty()) PaladiumWidgets.smallLines(g, text("how"), right, mapY + 72, RIGHT_W, 0.75F, 5, PaladiumGui.MUTED);

        boolean may = view.chooses() && view.delay() == 0;
        button(g, text("visit"), right, mapY + 128, half - 2, 16, mouseX, mouseY, true);
        button(g, text(sure ? "sure" : "change"), right + half + 2, mapY + 128, half - 2, 16, mouseX, mouseY, may);
        if (PaladiumGui.inside(mouseX, mouseY, right, mapY + 128, half - 2, 16)) g.renderTooltip(font, text("camp", view.camps()[2 * side.ordinal()], view.camps()[2 * side.ordinal() + 1]), mouseX, mouseY);
        else if (!may && PaladiumGui.inside(mouseX, mouseY, right + half + 2, mapY + 128, half - 2, 16)) {
            int hours = (view.delay() + 3599) / 3600;
            g.renderTooltip(font, view.chooses() ? text("wait", hours / 24, hours % 24) : text("not_leader"), mouseX, mouseY);
        }
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        if (view == null) return false;
        if (view.side() < 0) {
            for (Alignment side : Alignment.values()) {
                if (!view.chooses() || !PaladiumGui.inside(mouseX, mouseY, doorX(x, side) + 20, y + DOOR_Y + DOOR_H - 25, HALF - 40, 17)) continue;
                ask(Action.JOIN, "", side.ordinal(), 0);
                return true;
            }
            return false;
        }
        boolean was = sure;
        sure = false;
        int right = x + RIGHT, half = RIGHT_W / 2, row = y + MAP_Y + 128;
        if (PaladiumGui.inside(mouseX, mouseY, right, row, half - 2, 16)) {
            ask(Action.SET_HOME, "", 0, 0);
            onClose();
            return true;
        }
        if (!view.chooses() || view.delay() > 0 || !PaladiumGui.inside(mouseX, mouseY, right + half + 2, row, half - 2, 16)) return false;
        if (was) ask(Action.JOIN, "", 1 - view.side(), 0);
        else sure = true;
        return true;
    }
}
