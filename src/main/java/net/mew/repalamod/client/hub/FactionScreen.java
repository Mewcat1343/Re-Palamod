package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.faction.Faction;
import net.mew.repalamod.content.faction.FactionView;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.hub.Hub.Action;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Without a faction: founding one, invitations and the strongest. With one: its banner, relations, bank, members and land, each under a tab. */
public class FactionScreen extends HubScreen {
    private enum Tab { FACTION, RELATIONS, BANK, MEMBERS, LAND }

    private static final int TAB_X = 12, TAB_Y = 12, TAB_W = 53, TAB_H = 15, TOP = 34, ROW = 16, ROWS = 8, CELL = 11, MAP_X = 20, MAP_Y = 42;
    private static final int[] SIDES = {0xFF37D45A, 0xFF3FB8FF, 0xFFEF3926};
    private static final int MEMBER = 0, OFFICER = 1, LEADER = 2;
    @Nullable
    private FactionView view;
    private EditBox name, amount;
    private Tab tab = Tab.FACTION;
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
        screen.fields();
    }

    private void fields() {
        name.visible = view != null && view.name().isEmpty();
        amount.visible = view != null && !view.name().isEmpty() && tab == Tab.BANK;
        name.active = name.visible;
        amount.active = amount.visible;
        if (!name.visible) name.setFocused(false);
        if (!amount.visible) amount.setFocused(false);
    }

    @Override
    protected void init() {
        String typed = name == null ? "" : name.getValue(), sum = amount == null ? "" : amount.getValue();
        name = new EditBox(font, left() + 20, top() + 54, 96, 14, Component.translatable("screen.repalamod.faction.name"));
        name.setMaxLength(16);
        name.setFilter(text -> text.matches("[A-Za-z0-9_]*"));
        name.setValue(typed);
        name.setHint(Component.translatable("screen.repalamod.faction.name"));
        amount = new EditBox(font, left() + 22, top() + 92, 96, 14, Component.translatable("screen.repalamod.faction.amount"));
        amount.setMaxLength(10);
        amount.setFilter(text -> text.chars().allMatch(Character::isDigit));
        amount.setValue(sum);
        amount.setHint(Component.translatable("screen.repalamod.faction.amount"));
        addRenderableWidget(name);
        addRenderableWidget(amount);
        fields();
        ask(Action.SHOW, "", 0, 0);
    }

    @Override
    public void tick() {
        name.tick();
        amount.tick();
    }

    private boolean officer() {
        return view != null && view.rank() >= OFFICER;
    }

    @Override
    protected void frame(GuiGraphics g, int x, int y) {
        if (view == null || view.name().isEmpty()) super.frame(g, x, y);
        else PaladiumGui.frame(g, x, y, windowWidth, windowHeight);
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        if (view == null) return;
        if (view.name().isEmpty()) {
            alone(g, x, y, mouseX, mouseY);
            return;
        }
        for (Tab each : Tab.values()) PaladiumWidgets.tab(g, Component.translatable("screen.repalamod.faction.tab." + each.name().toLowerCase(Locale.ROOT)), x + TAB_X + each.ordinal() * (TAB_W + 1), y + TAB_Y, TAB_W, TAB_H, each == tab, mouseX, mouseY);
        switch (tab) {
            case FACTION -> own(g, x, y, mouseX, mouseY);
            case RELATIONS -> relations(g, x, y, mouseX, mouseY);
            case BANK -> bank(g, x, y, mouseX, mouseY);
            case MEMBERS -> members(g, x, y, mouseX, mouseY);
            case LAND -> land(g, x, y, mouseX, mouseY);
        }
    }

    private void alone(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        PaladiumGui.label(g, Component.translatable("screen.repalamod.faction.found"), x + 20, y + 42, PaladiumGui.WHITE);
        button(g, Component.translatable("screen.repalamod.faction.create"), x + 122, y + 53, 54, 16, mouseX, mouseY, name.getValue().length() >= 3);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.faction.invitations"), x + 20, y + 82, PaladiumGui.WHITE);
        if (view.invitations().isEmpty()) g.drawString(font, Component.translatable("screen.repalamod.faction.no_invitation"), x + 20, y + 95, PaladiumGui.MUTED, false);
        for (int i = 0; i < Math.min(5, view.invitations().size()); i++) {
            int row = y + 94 + i * 19;
            PaladiumWidgets.row(g, x + 20, row, 156, 17, false);
            g.drawString(font, view.invitations().get(i), x + 26, row + 5, PaladiumGui.WHITE, false);
            button(g, Component.translatable("screen.repalamod.faction.join"), x + 121, row + 1, 54, 15, mouseX, mouseY, true);
        }
        PaladiumGui.label(g, Component.translatable("screen.repalamod.faction.strongest"), x + 190, y + 42, PaladiumGui.WHITE);
        for (int i = 0; i < view.strongest().size(); i++) {
            FactionView.Known known = view.strongest().get(i);
            int row = y + 52 + i * 17;
            PaladiumWidgets.row(g, x + 190, row, 120, 15, false);
            g.drawString(font, (i + 1) + ". " + known.name(), x + 195, row + 4, i == 0 ? PaladiumGui.ORANGE : PaladiumGui.WHITE, false);
            String power = String.valueOf((int) known.power());
            g.drawString(font, power, x + 305 - font.width(power), row + 4, PaladiumGui.MUTED, false);
        }
        if (view.strongest().isEmpty()) g.drawString(font, Component.translatable("screen.repalamod.faction.none"), x + 190, y + 56, PaladiumGui.MUTED, false);
    }

    private void own(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        PaladiumGui.sprite(g, "menu/faction_banner", x + 15, y + TOP - 2, 76, 114);
        PaladiumGui.sprite(g, "menu/recube", x + 29, y + TOP + 14, 48, 48);
        PaladiumGui.centeredLabel(g, Component.translatable("screen.repalamod.faction.level", view.level()), x + 53, y + TOP + 72, PaladiumGui.WHITE);

        int middle = x + 100;
        PaladiumGui.title(g, Component.literal(view.name()), middle, y + TOP + 1, 118, PaladiumGui.WHITE, 0xFF5B5B5B);
        long online = view.members().stream().filter(FactionView.Member::online).count();
        PaladiumGui.sprite(g, "menu/online", middle - 2, y + TOP + 19, 10, 10);
        PaladiumWidgets.small(g, Component.translatable("screen.repalamod.faction.online", online, view.members().size()), middle + 10, y + TOP + 21, 0.75F, 0xFF5AD401);
        stat(g, "power", String.format(Locale.ROOT, "%.0f", view.power()), middle, y + TOP + 34, 56);
        stat(g, "land", String.valueOf(view.claims()), middle + 60, y + TOP + 34, 56);
        int from = Faction.needed(view.level()), to = Faction.needed(view.level() + 1);
        boolean top = view.level() >= Faction.TOP_LEVEL;
        PaladiumWidgets.small(g, Component.translatable("screen.repalamod.faction.level", view.level()), middle, y + TOP + 60, 0.7F, PaladiumGui.MUTED);
        g.fill(middle, y + TOP + 68, middle + 116, y + TOP + 79, 0xFF0C1E15);
        g.fill(middle, y + TOP + 68, middle + (top ? 116 : 116 * (view.experience() - from) / (to - from)), y + TOP + 79, 0xFF00C853);
        PaladiumGui.centeredLabel(g, Component.literal(top ? "MAX" : view.experience() - from + " / " + (to - from)), middle + 58, y + TOP + 71, PaladiumGui.WHITE);
        button(g, Component.translatable("screen.repalamod.faction.home"), middle, y + TOP + 86, 56, 14, mouseX, mouseY, view.home());
        button(g, Component.translatable("screen.repalamod.faction." + (leaving ? "sure" : "leave")), middle + 60, y + TOP + 86, 56, 14, mouseX, mouseY, true);

        PaladiumGui.label(g, Component.translatable("screen.repalamod.faction.allies"), x + 18, y + TOP + 121, PaladiumGui.WHITE);
        g.fill(x + 16, y + TOP + 130, x + 216, y + TOP + 162, PaladiumGui.PANEL);
        Component allies = view.allies().isEmpty() ? Component.translatable("screen.repalamod.faction.no_ally") : Component.literal(String.join(", ", view.allies()));
        PaladiumWidgets.smallLines(g, allies, x + 21, y + TOP + 135, 190, 0.8F, 3, view.allies().isEmpty() ? PaladiumGui.MUTED : 0xFF3FB8FF);

        int right = x + 226, w = windowWidth - 226 - 16;
        g.fill(right, y + TOP, right + w, y + TOP + 14, PaladiumGui.PANEL);
        PaladiumWidgets.fitted(g, Component.translatable("screen.repalamod.faction.members"), right + 5, y + TOP + 5, w - 26, PaladiumGui.WHITE);
        PaladiumWidgets.small(g, Component.literal(String.valueOf(view.members().size())), right + w - 13, y + TOP + 4, 0.8F, PaladiumGui.MUTED);
        for (int i = scroll; i < Math.min(view.members().size(), scroll + ROWS); i++) member(g, view.members().get(i), right, y + TOP + 17 + (i - scroll) * ROW, w, false, mouseX, mouseY);
        PaladiumWidgets.scrollBar(g, right + w + 1, y + TOP + 17, ROWS * ROW - 1, scroll, ROWS, view.members().size());
    }

    private void stat(GuiGraphics g, String word, String value, int x, int y, int w) {
        PaladiumWidgets.small(g, Component.translatable("screen.repalamod.faction.stat." + word), x, y, 0.7F, PaladiumGui.MUTED);
        g.fill(x, y + 8, x + w, y + 22, PaladiumGui.PANEL);
        PaladiumGui.sprite(g, word.equals("power") ? "menu/power" : "menu/category", x + 4, y + 10, word.equals("power") ? 7 : 10, 10);
        PaladiumGui.label(g, Component.literal(value), x + 19, y + 13, PaladiumGui.WHITE);
    }

    /** @param tools with the marks that raise, lower and send away */
    private void member(GuiGraphics g, FactionView.Member member, int x, int y, int w, boolean tools, int mouseX, int mouseY) {
        boolean over = PaladiumGui.inside(mouseX, mouseY, x, y, w, ROW - 1);
        g.fill(x, y, x + w, y + ROW - 1, over ? 0xFF2C2B33 : PaladiumGui.PANEL);
        if (member.rank() == LEADER) PaladiumGui.sprite(g, "expedition/crown", x + 4, y + 3, 9, 9);
        else if (member.rank() == OFFICER) g.drawString(font, "\u2605", x + 5, y + 4, PaladiumGui.ORANGE, false);
        g.drawString(font, font.plainSubstrByWidth(member.name(), w - (tools ? 48 : 20)), x + 16, y + 4, member.online() ? PaladiumGui.WHITE : PaladiumGui.MUTED, false);
        if (!tools || !over) return;
        if (view.rank() == LEADER && member.rank() < LEADER) g.drawString(font, member.rank() == OFFICER ? "\u25bc" : "\u25b2", x + w - 28, y + 4, member.rank() == OFFICER ? PaladiumGui.ORANGE : PaladiumGui.GREEN, false);
        if (view.rank() > member.rank()) PaladiumGui.sprite(g, "expedition/kick", x + w - 13, y + 4, 8, 8);
    }

    // --- Relations ----------------------------------------------------------------------------------------------------

    /** The allies first, then the strongest of the others. */
    private List<String> known() {
        List<String> names = new ArrayList<>(view.allies());
        for (FactionView.Known known : view.strongest()) if (!known.name().equals(view.name()) && !names.contains(known.name())) names.add(known.name());
        return names;
    }

    private void relations(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        List<String> names = known();
        if (names.isEmpty()) PaladiumGui.centeredLabel(g, Component.translatable("screen.repalamod.faction.none"), x + windowWidth / 2.0F, y + 100, PaladiumGui.MUTED);
        for (int i = scroll; i < Math.min(names.size(), scroll + ROWS); i++) {
            int row = y + TOP + 4 + (i - scroll) * 19;
            boolean ally = view.allies().contains(names.get(i));
            PaladiumWidgets.row(g, x + 16, row, windowWidth - 34, 17, false);
            g.fill(x + 19, row + 3, x + 22, row + 14, ally ? SIDES[1] : SIDES[2]);
            g.drawString(font, names.get(i), x + 28, row + 5, PaladiumGui.WHITE, false);
            Component state = Component.translatable("screen.repalamod.faction." + (ally ? "ally" : "neutral"));
            PaladiumWidgets.small(g, state, x + 170, row + 6, 0.8F, ally ? SIDES[1] : PaladiumGui.MUTED);
            button(g, Component.translatable("screen.repalamod.faction." + (ally ? "break" : "propose")), x + 238, row + 1, 72, 15, mouseX, mouseY, officer());
        }
        PaladiumWidgets.scrollBar(g, x + windowWidth - 15, y + TOP + 4, ROWS * 19 - 2, scroll, ROWS, names.size());
    }

    // --- Bank ---------------------------------------------------------------------------------------------------------

    private void bank(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        g.fill(x + 16, y + TOP + 4, x + 190, y + 134, PaladiumGui.PANEL);
        PaladiumWidgets.small(g, Component.translatable("screen.repalamod.faction.balance"), x + 22, y + TOP + 10, 0.8F, PaladiumGui.MUTED);
        PaladiumGui.title(g, Economy.text(view.bank()), x + 22, y + TOP + 22, 160, 0xFF5AD401, 0xFF00882E);
        button(g, Component.translatable("screen.repalamod.faction.deposit"), x + 22, y + 112, 76, 15, mouseX, mouseY, !amount.getValue().isEmpty());
        button(g, Component.translatable("screen.repalamod.faction.withdraw"), x + 102, y + 112, 76, 15, mouseX, mouseY, officer() && !amount.getValue().isEmpty());
        g.fill(x + 196, y + TOP + 4, x + windowWidth - 16, y + 134, PaladiumGui.PANEL);
        PaladiumWidgets.small(g, Component.translatable("screen.repalamod.faction.chest"), x + 202, y + TOP + 10, 0.8F, PaladiumGui.MUTED);
        g.pose().pushPose();
        g.pose().translate(x + 230, y + 56, 0);
        g.pose().scale(3, 3, 1);
        g.renderItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CHEST), 0, 0);
        g.pose().popPose();
        button(g, Component.translatable("screen.repalamod.faction.open"), x + 202, y + 112, 106, 15, mouseX, mouseY, true);
        PaladiumWidgets.smallLines(g, Component.translatable("screen.repalamod.faction.bank.info"), x + 18, y + 146, windowWidth - 36, 0.85F, 4, PaladiumGui.MUTED);
    }

    // --- Members ------------------------------------------------------------------------------------------------------

    private List<?> rows() {
        return inviting ? view.guests() : view.members();
    }

    private static int memberX(int x, int i) {
        return x + 16 + i % 2 * 148;
    }

    private int memberY(int y, int i) {
        return y + TOP + 22 + (i / 2 - scroll) * ROW;
    }

    private void members(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        List<?> rows = rows();
        g.fill(x + 16, y + TOP + 2, x + 226, y + TOP + 18, PaladiumGui.PANEL);
        PaladiumGui.label(g, Component.translatable("screen.repalamod.faction." + (inviting ? "guests" : "members")), x + 22, y + TOP + 8, PaladiumGui.WHITE);
        g.drawString(font, String.valueOf(rows.size()), x + 220 - font.width(String.valueOf(rows.size())), y + TOP + 6, PaladiumGui.MUTED, false);
        button(g, Component.translatable("screen.repalamod.faction." + (inviting ? "members" : "invite")), x + 230, y + TOP + 2, 80, 16, mouseX, mouseY, inviting || officer());
        if (rows.isEmpty()) g.drawString(font, Component.translatable("screen.repalamod.faction.nobody"), x + 22, y + TOP + 28, PaladiumGui.MUTED, false);
        for (int i = scroll * 2; i < Math.min(rows.size(), (scroll + ROWS) * 2); i++) {
            int left = memberX(x, i), top = memberY(y, i);
            if (rows.get(i) instanceof FactionView.Member member) {
                member(g, member, left, top, 145, true, mouseX, mouseY);
            } else {
                boolean over = PaladiumGui.inside(mouseX, mouseY, left, top, 145, ROW - 1);
                g.fill(left, top, left + 145, top + ROW - 1, over ? 0xFF2C2B33 : PaladiumGui.PANEL);
                g.drawString(font, (String) rows.get(i), left + 6, top + 4, PaladiumGui.WHITE, false);
                g.drawString(font, "+", left + 133, top + 4, over ? PaladiumGui.GREEN : PaladiumGui.MUTED, false);
            }
        }
        PaladiumWidgets.scrollBar(g, x + windowWidth - 16, y + TOP + 22, ROWS * ROW - 1, scroll, ROWS, (rows.size() + 1) / 2);
    }

    // --- Land ---------------------------------------------------------------------------------------------------------

    private void land(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int side = FactionView.SIDE, mapX = x + MAP_X, mapY = y + MAP_Y, right = mapX + side * CELL + 12, w = x + windowWidth - 18 - right;
        g.fill(mapX - 2, mapY - 2, mapX + side * CELL + 1, mapY + side * CELL + 1, PaladiumGui.EDGE);
        for (int i = 0; i < side * side; i++) {
            int cellX = mapX + i % side * CELL, cellY = mapY + i / side * CELL, owner = view.land()[i];
            g.fill(cellX, cellY, cellX + CELL - 1, cellY + CELL - 1, owner == 0 ? PaladiumGui.SLOT : SIDES[view.owners().get(owner - 1).side()]);
            if (i == side * side / 2) g.fill(cellX + 3, cellY + 3, cellX + CELL - 4, cellY + CELL - 4, PaladiumGui.WHITE);
            if (PaladiumGui.inside(mouseX, mouseY, cellX, cellY, CELL, CELL)) PaladiumGui.outline(g, cellX - 1, cellY - 1, CELL + 1, CELL + 1, PaladiumGui.WHITE);
        }
        String[] legend = {"ours", "ally", "enemy"};
        for (int i = 0; i < legend.length; i++) {
            g.fill(right, mapY + 2 + i * 14, right + 9, mapY + 11 + i * 14, SIDES[i]);
            PaladiumWidgets.small(g, Component.translatable("screen.repalamod.faction.land." + legend[i]), right + 14, mapY + 3 + i * 14, 0.85F, PaladiumGui.WHITE);
        }
        PaladiumWidgets.smallLines(g, Component.translatable("screen.repalamod.faction.land.info"), right, mapY + 50, w, 0.8F, 5, PaladiumGui.MUTED);
        button(g, Component.translatable("screen.repalamod.faction.set_home"), right, mapY + side * CELL - 16, w, 16, mouseX, mouseY, officer());
        int over = cell(x, y, mouseX, mouseY);
        if (over < 0) return;
        int owner = view.land()[over];
        g.renderTooltip(font, owner == 0 ? Component.translatable(officer() ? "screen.repalamod.faction.claim" : "screen.repalamod.faction.free") : Component.literal(view.owners().get(owner - 1).name()), mouseX, mouseY);
    }

    private static int cell(int x, int y, double mouseX, double mouseY) {
        int side = FactionView.SIDE;
        return PaladiumGui.inside(mouseX, mouseY, x + MAP_X, y + MAP_Y, side * CELL, side * CELL) ? (int) (mouseX - x - MAP_X) / CELL + (int) (mouseY - y - MAP_Y) / CELL * side : -1;
    }

    // --- Clicks -------------------------------------------------------------------------------------------------------

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        if (view == null) return false;
        if (view.name().isEmpty()) {
            if (name.getValue().length() >= 3 && PaladiumGui.inside(mouseX, mouseY, x + 122, y + 53, 54, 16)) {
                ask(Action.CREATE, name.getValue(), 0, 0);
                return true;
            }
            for (int i = 0; i < Math.min(5, view.invitations().size()); i++) {
                if (!PaladiumGui.inside(mouseX, mouseY, x + 121, y + 95 + i * 19, 54, 15)) continue;
                ask(Action.JOIN, view.invitations().get(i), 0, 0);
                return true;
            }
            return false;
        }
        boolean wasLeaving = leaving;
        leaving = false;
        for (Tab each : Tab.values()) {
            if (!PaladiumGui.inside(mouseX, mouseY, x + TAB_X + each.ordinal() * (TAB_W + 1), y + TAB_Y, TAB_W, TAB_H)) continue;
            tab = each;
            scroll = 0;
            inviting = false;
            fields();
            return true;
        }
        return switch (tab) {
            case FACTION -> {
                if (view.home() && PaladiumGui.inside(mouseX, mouseY, x + 100, y + TOP + 86, 56, 14)) {
                    minecraft.player.connection.sendCommand("f home");
                    onClose();
                } else if (PaladiumGui.inside(mouseX, mouseY, x + 160, y + TOP + 86, 56, 14)) {
                    if (wasLeaving) ask(Action.LEAVE, "", 0, 0);
                    else leaving = true;
                } else {
                    yield false;
                }
                yield true;
            }
            case RELATIONS -> {
                List<String> names = known();
                for (int i = scroll; officer() && i < Math.min(names.size(), scroll + ROWS); i++) {
                    if (!PaladiumGui.inside(mouseX, mouseY, x + 238, y + TOP + 5 + (i - scroll) * 19, 72, 15)) continue;
                    ask(view.allies().contains(names.get(i)) ? Action.NEUTRAL : Action.ALLY, names.get(i), 0, 0);
                    yield true;
                }
                yield false;
            }
            case BANK -> {
                boolean deposit = PaladiumGui.inside(mouseX, mouseY, x + 22, y + 112, 76, 15), withdraw = officer() && PaladiumGui.inside(mouseX, mouseY, x + 102, y + 112, 76, 15);
                if (PaladiumGui.inside(mouseX, mouseY, x + 202, y + 112, 106, 15)) {
                    minecraft.player.connection.sendCommand("f chest");
                    onClose();
                    yield true;
                }
                if (!deposit && !withdraw || amount.getValue().isEmpty()) yield false;
                minecraft.player.connection.sendCommand((deposit ? "f deposit " : "f withdraw ") + amount.getValue());
                amount.setValue("");
                ask(Action.SHOW, "", 0, 0);
                yield true;
            }
            case MEMBERS -> {
                if ((inviting || officer()) && PaladiumGui.inside(mouseX, mouseY, x + 230, y + TOP + 2, 80, 16)) {
                    inviting = !inviting;
                    scroll = 0;
                    yield true;
                }
                List<?> rows = rows();
                for (int i = scroll * 2; i < Math.min(rows.size(), (scroll + ROWS) * 2); i++) {
                    int left = memberX(x, i);
                    if (!PaladiumGui.inside(mouseX, mouseY, left, memberY(y, i), 145, ROW - 1)) continue;
                    if (!(rows.get(i) instanceof FactionView.Member member)) ask(Action.INVITE, (String) rows.get(i), 0, 0);
                    else if (view.rank() > member.rank() && mouseX >= left + 130) ask(Action.KICK, member.name(), 0, 0);
                    else if (view.rank() == LEADER && member.rank() < LEADER && mouseX >= left + 114) ask(member.rank() == MEMBER ? Action.PROMOTE : Action.DEMOTE, member.name(), 0, 0);
                    else yield false;
                    yield true;
                }
                yield false;
            }
            case LAND -> {
                int right = x + MAP_X + FactionView.SIDE * CELL + 12, cell = cell(x, y, mouseX, mouseY);
                if (!officer()) yield false;
                if (PaladiumGui.inside(mouseX, mouseY, right, y + MAP_Y + FactionView.SIDE * CELL - 16, x + windowWidth - 18 - right, 16)) {
                    ask(Action.SET_HOME, "", 0, 0);
                    yield true;
                }
                if (cell < 0) yield false;
                int owner = view.land()[cell];
                boolean ours = owner > 0 && view.owners().get(owner - 1).side() == 0;
                ask(ours ? Action.UNCLAIM : Action.CLAIM, "", cell % FactionView.SIDE - FactionView.REACH, cell / FactionView.SIDE - FactionView.REACH);
                yield true;
            }
        };
    }

    @Override
    protected void wheel(double mouseX, double mouseY, int way) {
        if (view == null || view.name().isEmpty()) return;
        int all = switch (tab) {
            case FACTION -> view.members().size();
            case RELATIONS -> known().size();
            case MEMBERS -> (rows().size() + 1) / 2;
            default -> 0;
        };
        scroll = Math.max(0, Math.min(Math.max(0, all - ROWS), scroll + way));
    }
}
