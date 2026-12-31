package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.faction.Faction;
import net.mew.repalamod.content.faction.FactionView;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.hub.Hub.Action;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/** Without a faction: founding one, invitations and the strongest. With one: its members and the map of the land. */
public class FactionScreen extends HubScreen {
    private static final int LIST_X = 20, LIST_Y = 56, LIST_W = 156, ROW = 14, ROWS = 6, MAP_X = 190, MAP_Y = 42, CELL = 9, CHEST_Y = 159;
    private static final int[] SIDES = {0xFF37D45A, 0xFF3FB8FF, 0xFFEF3926};
    private static final int MEMBER = 0, OFFICER = 1, LEADER = 2;
    @Nullable
    private FactionView view;
    private EditBox name;
    private boolean inviting, leaving;
    private int scroll;

    public FactionScreen() {
        super(Hub.Page.FACTION);
    }

    static void receive(FactionView received) {
        if (!(Minecraft.getInstance().screen instanceof FactionScreen screen)) return;
        screen.view = received;
        screen.leaving = false;
        if (!received.message().getString().isEmpty()) screen.message = received.message();
        screen.name.visible = received.name().isEmpty();
        screen.name.active = screen.name.visible;
    }

    @Override
    protected void init() {
        String typed = name == null ? "" : name.getValue();
        name = new EditBox(font, left() + LIST_X, top() + 54, 96, 14, Component.translatable("screen.repalamod.faction.name"));
        name.setMaxLength(16);
        name.setFilter(text -> text.matches("[A-Za-z0-9_]*"));
        name.setValue(typed);
        name.setHint(Component.translatable("screen.repalamod.faction.name"));
        name.visible = view != null && view.name().isEmpty();
        addRenderableWidget(name);
        ask(Action.SHOW, "", 0, 0);
    }

    @Override
    public void tick() {
        name.tick();
    }

    private boolean officer() {
        return view != null && view.rank() >= OFFICER;
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        if (view == null) return;
        if (view.name().isEmpty()) alone(g, x, y, mouseX, mouseY);
        else own(g, x, y, mouseX, mouseY);
    }

    private void alone(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        PaladiumGui.label(g, Component.translatable("screen.repalamod.faction.found"), x + LIST_X, y + 42, PaladiumGui.WHITE);
        button(g, Component.translatable("screen.repalamod.faction.create"), x + LIST_X + 102, y + 53, 54, 16, mouseX, mouseY, name.getValue().length() >= 3);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.faction.invitations"), x + LIST_X, y + 82, PaladiumGui.WHITE);
        if (view.invitations().isEmpty()) g.drawString(font, Component.translatable("screen.repalamod.faction.no_invitation"), x + LIST_X, y + 95, PaladiumGui.MUTED, false);
        for (int i = 0; i < Math.min(5, view.invitations().size()); i++) {
            int row = y + 94 + i * 18;
            g.drawString(font, view.invitations().get(i), x + LIST_X, row + 4, PaladiumGui.WHITE, false);
            button(g, Component.translatable("screen.repalamod.faction.join"), x + LIST_X + 102, row, 54, 15, mouseX, mouseY, true);
        }
        PaladiumGui.label(g, Component.translatable("screen.repalamod.faction.strongest"), x + MAP_X, y + 42, PaladiumGui.WHITE);
        for (int i = 0; i < view.strongest().size(); i++) {
            FactionView.Known known = view.strongest().get(i);
            g.drawString(font, (i + 1) + ". " + known.name(), x + MAP_X, y + 56 + i * 16, i == 0 ? PaladiumGui.ORANGE : PaladiumGui.WHITE, false);
            String power = String.valueOf((int) known.power());
            g.drawString(font, power, x + WIDTH - 20 - font.width(power), y + 56 + i * 16, PaladiumGui.MUTED, false);
        }
        if (view.strongest().isEmpty()) g.drawString(font, Component.translatable("screen.repalamod.faction.none"), x + MAP_X, y + 56, PaladiumGui.MUTED, false);
    }

    private List<?> rows() {
        return inviting ? view.guests() : view.members();
    }

    private void own(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        PaladiumGui.label(g, Component.literal(view.name()), x + LIST_X, y + 43, PaladiumGui.ORANGE);
        Component power = Component.translatable("screen.repalamod.faction.power", String.format(Locale.ROOT, "%.0f", view.power()), view.claims());
        g.drawString(font, power, x + LIST_X + LIST_W - font.width(power), y + 40, PaladiumGui.MUTED, false);
        g.fill(x + LIST_X, y + LIST_Y - 3, x + LIST_X + LIST_W, y + LIST_Y + ROWS * ROW + 1, PaladiumGui.PANEL);
        PaladiumGui.outline(g, x + LIST_X, y + LIST_Y - 3, LIST_W, ROWS * ROW + 4, PaladiumGui.EDGE);
        List<?> rows = rows();
        if (rows.isEmpty()) g.drawString(font, Component.translatable("screen.repalamod.faction.nobody"), x + LIST_X + 6, y + LIST_Y + 3, PaladiumGui.MUTED, false);
        for (int i = scroll; i < Math.min(rows.size(), scroll + ROWS); i++) {
            int row = y + LIST_Y + (i - scroll) * ROW;
            boolean over = PaladiumGui.inside(mouseX, mouseY, x + LIST_X, row, LIST_W, ROW);
            if (over) g.fill(x + LIST_X + 1, row, x + LIST_X + LIST_W - 1, row + ROW - 1, 0x20FFFFFF);
            if (rows.get(i) instanceof FactionView.Member member) {
                if (member.rank() == LEADER) PaladiumGui.sprite(g, "expedition/crown", x + LIST_X + 4, row + 2, 9, 9);
                else if (member.rank() == OFFICER) g.drawString(font, "\u2605", x + LIST_X + 5, row + 3, PaladiumGui.ORANGE, false);
                g.drawString(font, font.plainSubstrByWidth(member.name(), 92), x + LIST_X + 17, row + 3, member.online() ? PaladiumGui.WHITE : PaladiumGui.MUTED, false);
                if (!over) continue;
                if (view.rank() == LEADER && member.rank() < LEADER) g.drawString(font, member.rank() == OFFICER ? "\u25bc" : "\u25b2", x + LIST_X + LIST_W - 28, row + 3, member.rank() == OFFICER ? PaladiumGui.ORANGE : PaladiumGui.GREEN, false);
                if (view.rank() > member.rank()) PaladiumGui.sprite(g, "expedition/kick", x + LIST_X + LIST_W - 14, row + 3, 8, 8);
            } else {
                g.drawString(font, (String) rows.get(i), x + LIST_X + 6, row + 3, PaladiumGui.WHITE, false);
                if (over) g.drawString(font, "+", x + LIST_X + LIST_W - 13, row + 3, PaladiumGui.GREEN, false);
            }
        }
        int at = y + LIST_Y + ROWS * ROW + 5, from = Faction.needed(view.level()), to = Faction.needed(view.level() + 1);
        boolean top = view.level() >= Faction.TOP_LEVEL;
        g.drawString(font, Component.translatable("screen.repalamod.faction.level", view.level()), x + LIST_X, at, PaladiumGui.WHITE, false);
        String progress = top ? "MAX" : view.experience() - from + " / " + (to - from);
        g.drawString(font, progress, x + LIST_X + LIST_W - font.width(progress), at, PaladiumGui.MUTED, false);
        g.fill(x + LIST_X, at + 10, x + LIST_X + LIST_W, at + 13, PaladiumGui.SLOT);
        g.fill(x + LIST_X, at + 10, x + LIST_X + (top ? LIST_W : LIST_W * (view.experience() - from) / (to - from)), at + 13, PaladiumGui.ORANGE);
        button(g, Component.translatable("screen.repalamod.faction.chest"), x + LIST_X, y + CHEST_Y, 76, 14, mouseX, mouseY, true);
        button(g, Component.translatable("screen.repalamod.faction.bank_name"), x + LIST_X + 80, y + CHEST_Y, 76, 14, mouseX, mouseY, true);
        if (PaladiumGui.inside(mouseX, mouseY, x + LIST_X + 80, y + CHEST_Y, 76, 14)) g.renderTooltip(font, Component.translatable("screen.repalamod.faction.bank", Economy.text(view.bank())), mouseX, mouseY);
        button(g, Component.translatable("screen.repalamod.faction." + (inviting ? "members" : "invite")), x + LIST_X, y + 175, 76, 16, mouseX, mouseY, inviting || officer());
        button(g, Component.translatable("screen.repalamod.faction." + (leaving ? "sure" : "leave")), x + LIST_X + 80, y + 175, 76, 16, mouseX, mouseY, true);
        button(g, Component.translatable("screen.repalamod.faction.home"), x + MAP_X, y + 175, 58, 16, mouseX, mouseY, view.home());
        button(g, Component.translatable("screen.repalamod.faction.set_home"), x + MAP_X + 62, y + 175, 58, 16, mouseX, mouseY, officer());
        map(g, x + MAP_X, y + MAP_Y, mouseX, mouseY);
    }

    private void map(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int side = FactionView.SIDE;
        g.fill(x - 1, y - 1, x + side * CELL, y + side * CELL, PaladiumGui.EDGE);
        for (int i = 0; i < side * side; i++) {
            int cellX = x + i % side * CELL, cellY = y + i / side * CELL, owner = view.land()[i];
            g.fill(cellX, cellY, cellX + CELL - 1, cellY + CELL - 1, owner == 0 ? PaladiumGui.SLOT : SIDES[view.owners().get(owner - 1).side()]);
            if (i == side * side / 2) g.fill(cellX + 2, cellY + 2, cellX + CELL - 3, cellY + CELL - 3, PaladiumGui.WHITE);
            if (PaladiumGui.inside(mouseX, mouseY, cellX, cellY, CELL, CELL)) {
                PaladiumGui.outline(g, cellX - 1, cellY - 1, CELL + 1, CELL + 1, PaladiumGui.WHITE);
            }
        }
        int over = cell(x, y, mouseX, mouseY);
        if (over < 0) return;
        int owner = view.land()[over];
        Component text = owner == 0 ? Component.translatable(officer() ? "screen.repalamod.faction.claim" : "screen.repalamod.faction.free") : Component.literal(view.owners().get(owner - 1).name());
        g.renderTooltip(font, text, mouseX, mouseY);
    }

    private static int cell(int x, int y, double mouseX, double mouseY) {
        int side = FactionView.SIDE;
        return PaladiumGui.inside(mouseX, mouseY, x, y, side * CELL, side * CELL) ? (int) (mouseX - x) / CELL + (int) (mouseY - y) / CELL * side : -1;
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        if (view == null) return false;
        if (view.name().isEmpty()) {
            if (name.getValue().length() >= 3 && PaladiumGui.inside(mouseX, mouseY, x + LIST_X + 102, y + 53, 54, 16)) {
                ask(Action.CREATE, name.getValue(), 0, 0);
                return true;
            }
            for (int i = 0; i < Math.min(5, view.invitations().size()); i++) {
                if (!PaladiumGui.inside(mouseX, mouseY, x + LIST_X + 102, y + 94 + i * 18, 54, 15)) continue;
                ask(Action.JOIN, view.invitations().get(i), 0, 0);
                return true;
            }
            return false;
        }
        boolean wasLeaving = leaving;
        leaving = false;
        List<?> rows = rows();
        for (int i = scroll; i < Math.min(rows.size(), scroll + ROWS); i++) {
            int row = y + LIST_Y + (i - scroll) * ROW;
            if (!PaladiumGui.inside(mouseX, mouseY, x + LIST_X, row, LIST_W, ROW)) continue;
            if (rows.get(i) instanceof FactionView.Member member) {
                if (view.rank() > member.rank() && mouseX >= x + LIST_X + LIST_W - 16) ask(Action.KICK, member.name(), 0, 0);
                else if (view.rank() == LEADER && member.rank() < LEADER && mouseX >= x + LIST_X + LIST_W - 31) ask(member.rank() == MEMBER ? Action.PROMOTE : Action.DEMOTE, member.name(), 0, 0);
                else return false;
            } else {
                ask(Action.INVITE, (String) rows.get(i), 0, 0);
            }
            return true;
        }
        if (PaladiumGui.inside(mouseX, mouseY, x + LIST_X, y + CHEST_Y, 76, 14)) {
            minecraft.player.connection.sendCommand("f chest");
            onClose();
        } else if (PaladiumGui.inside(mouseX, mouseY, x + LIST_X + 80, y + CHEST_Y, 76, 14)) {
            minecraft.setScreen(new ChatScreen(officer() && hasShiftDown() ? "/f withdraw " : "/f deposit "));
        } else if (PaladiumGui.inside(mouseX, mouseY, x + LIST_X, y + 175, 76, 16) && (inviting || officer())) {
            inviting = !inviting;
            scroll = 0;
        } else if (PaladiumGui.inside(mouseX, mouseY, x + LIST_X + 80, y + 175, 76, 16)) {
            if (wasLeaving) ask(Action.LEAVE, "", 0, 0);
            else leaving = true;
        } else if (view.home() && PaladiumGui.inside(mouseX, mouseY, x + MAP_X, y + 175, 58, 16)) {
            minecraft.player.connection.sendCommand("f home");
            onClose();
        } else if (officer() && PaladiumGui.inside(mouseX, mouseY, x + MAP_X + 62, y + 175, 58, 16)) {
            ask(Action.SET_HOME, "", 0, 0);
        } else {
            int cell = cell(x + MAP_X, y + MAP_Y, mouseX, mouseY);
            if (cell < 0 || !officer()) return false;
            int owner = view.land()[cell];
            boolean ours = owner > 0 && view.owners().get(owner - 1).side() == 0;
            ask(ours ? Action.UNCLAIM : Action.CLAIM, "", cell % FactionView.SIDE - FactionView.REACH, cell / FactionView.SIDE - FactionView.REACH);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (view != null) scroll = Math.max(0, Math.min(Math.max(0, rows().size() - ROWS), scroll - (int) Math.signum(amount)));
        return true;
    }
}
