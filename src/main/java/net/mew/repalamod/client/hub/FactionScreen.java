package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.Heads;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.client.gui.PaladiumWidgets.Look;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.faction.Faction;
import net.mew.repalamod.content.faction.FactionQuests;
import net.mew.repalamod.content.faction.FactionView;
import net.mew.repalamod.content.faction.Village;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The window of a faction: its pages in a column on the left. Without a faction it is a smaller window, with a question
 * mark and two ways on: joining one or founding one.
 */
public class FactionScreen extends HubScreen {
    private enum Tab {
        FACTION("custom_blason"), MEMBERS("more_faction_players"), BANK("gold_b"), RANKING("platinum"), QUESTS("motd"), VILLAGE("faction_home"), RELATIONS("faction_chat"), LAND("obtaining_claims");

        private final String icon;

        Tab(String icon) {
            this.icon = "faction/" + icon;
        }
    }

    private enum Door { ASK, JOIN, FOUND }

    private static final int W = 420, H = 236, SIDE_X = 12, SIDE_Y = 40, SIDE_W = 92, SIDE_ROW = 22, LEFT = 114, TOP = 40, WIDE = W - 16 - LEFT, CELL = 12;
    private static final int[] SIDES = {0xFF37D45A, 0xFF3FB8FF, 0xFFEF3926};
    private static final String[] LEAGUES = {"diamond", "platinum", "gold", "silver", "bronze"}, BUILDINGS = {"more_faction_players", "obtaining_claims", "reduced_damages", "gold_a", "cooldown_tp_b"};
    private static final int MEMBER = 0, OFFICER = 1, LEADER = 2, DIM = 0xFF1B1B20, LINE = 0xFF2C2B33;
    /** Kept while the window is closed. */
    private static Tab tab = Tab.FACTION;
    @Nullable
    private FactionView view;
    private EditBox name, amount;
    private Door door = Door.ASK;
    private boolean leaving;
    /** A question asked a second time before a member is sent away or made the leader. */
    private String sure = "";
    private int scroll;
    private long receivedAt;

    public FactionScreen() {
        super(Hub.Page.FACTION, W, H);
    }

    static void receive(FactionView received) {
        if (!(Minecraft.getInstance().screen instanceof FactionScreen screen)) return;
        screen.view = received;
        screen.receivedAt = System.currentTimeMillis();
        screen.leaving = false;
        screen.sure = "";
        if (!received.name().isEmpty()) screen.door = Door.ASK;
        if (!received.message().getString().isEmpty()) screen.message = received.message();
        screen.fields();
    }

    private void fields() {
        name.visible = view != null && view.name().isEmpty() && door == Door.FOUND;
        amount.visible = view != null && !view.name().isEmpty() && tab == Tab.BANK;
        name.active = name.visible;
        amount.active = amount.visible;
        if (!name.visible) name.setFocused(false);
        if (!amount.visible) amount.setFocused(false);
    }

    @Override
    protected void init() {
        String typed = name == null ? "" : name.getValue(), sum = amount == null ? "" : amount.getValue();
        name = new EditBox(font, left() + W / 2 - 80, top() + 108, 160, 18, Component.translatable("screen.repalamod.faction.name"));
        name.setMaxLength(16);
        name.setFilter(text -> text.matches("[A-Za-z0-9_]*"));
        name.setValue(typed);
        name.setHint(Component.translatable("screen.repalamod.faction.name"));
        amount = new EditBox(font, left() + LEFT + 8, top() + TOP + 49, 124, 15, Component.translatable("screen.repalamod.faction.amount"));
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

    private static Component text(String key, Object... values) {
        return Component.translatable("screen.repalamod.faction." + key, values);
    }

    private boolean officer() {
        return view != null && view.rank() >= OFFICER;
    }

    private static boolean has(Tab tab) {
        return tab != Tab.QUESTS || Profiles.current().is(Toggle.QUESTS);
    }

    // --- Without a faction --------------------------------------------------------------------------------------------

    private void alone(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int middle = x + W / 2;
        switch (door) {
            case ASK -> {
                float beat = 1 + 0.03F * (float) Math.sin(System.currentTimeMillis() / 350.0);
                g.pose().pushPose();
                g.pose().translate(middle, y + 77, 0);
                g.pose().scale(beat, beat, 1);
                PaladiumGui.sprite(g, "faction/interrogation", -25, -25, 50, 50);
                g.pose().popPose();
                PaladiumGui.centeredTitle(g, text("alone"), middle, y + 112, W - 60, PaladiumGui.WHITE, 0xFF5B5B5B);
                g.drawCenteredString(font, text("alone.info"), middle, y + 132, PaladiumGui.MUTED);
                button(g, text("join"), middle - 124, y + 156, 120, 24, mouseX, mouseY, true);
                PaladiumWidgets.button(g, text("create"), middle + 4, y + 156, 120, 24, mouseX, mouseY, true, Look.GOLD);
                if (!view.invitations().isEmpty()) g.drawCenteredString(font, text("invited_by", String.join(", ", view.invitations())), middle, y + 192, PaladiumGui.ORANGE);
            }
            case FOUND -> {
                PaladiumGui.centeredTitle(g, text("found"), middle, y + 62, W - 60, PaladiumGui.WHITE, 0xFF5B5B5B);
                g.drawCenteredString(font, text("found.info"), middle, y + 84, PaladiumGui.MUTED);
                button(g, text("back"), middle - 80, y + 140, 50, 18, mouseX, mouseY, true);
                PaladiumWidgets.button(g, text("create"), middle - 26, y + 140, 106, 18, mouseX, mouseY, name.getValue().length() >= 3, Look.GOLD);
            }
            case JOIN -> {
                List<FactionView.Known> all = open();
                if (all.isEmpty()) g.drawCenteredString(font, text("none"), middle, y + 110, PaladiumGui.MUTED);
                for (int i = scroll; i < Math.min(all.size(), scroll + 7); i++) {
                    FactionView.Known known = all.get(i);
                    int row = y + TOP + 2 + (i - scroll) * 22;
                    boolean invited = view.invitations().contains(known.name()), asked = view.asking().contains(known.name()), full = known.members() >= known.most();
                    PaladiumWidgets.row(g, x + 18, row, W - 40, 20, false);
                    Heads.draw(g, known.leader(), x + 23, row + 4, 12);
                    g.drawString(font, known.name(), x + 41, row + 6, invited ? PaladiumGui.ORANGE : PaladiumGui.WHITE, false);
                    PaladiumWidgets.small(g, text("join.info", known.level(), known.members(), known.most(), (int) known.power()), x + 150, row + 7, 0.8F, PaladiumGui.MUTED);
                    PaladiumWidgets.button(g, text(invited ? "join" : asked ? "asked" : "apply"), x + W - 110, row + 2, 84, 16, mouseX, mouseY, !asked && !full || invited, invited ? Look.GOLD : Look.RED);
                }
                PaladiumWidgets.scrollBar(g, x + W - 19, y + TOP + 2, 152, scroll, 7, all.size());
                button(g, text("back"), x + 18, y + H - 36, 60, 17, mouseX, mouseY, true);
            }
        }
    }

    /** Those that invite first. */
    private List<FactionView.Known> open() {
        List<FactionView.Known> all = new ArrayList<>(view.strongest());
        all.sort(java.util.Comparator.comparing(known -> !view.invitations().contains(known.name())));
        return all;
    }

    private boolean pressAlone(int x, int y, double mouseX, double mouseY) {
        int middle = x + W / 2;
        switch (door) {
            case ASK -> {
                boolean join = PaladiumGui.inside(mouseX, mouseY, middle - 124, y + 156, 120, 24);
                if (!join && !PaladiumGui.inside(mouseX, mouseY, middle + 4, y + 156, 120, 24)) return false;
                door = join ? Door.JOIN : Door.FOUND;
                scroll = 0;
                fields();
                if (!join) setFocused(name);
                name.setFocused(!join);
                return true;
            }
            case FOUND -> {
                if (PaladiumGui.inside(mouseX, mouseY, middle - 80, y + 140, 50, 18)) return back();
                if (name.getValue().length() < 3 || !PaladiumGui.inside(mouseX, mouseY, middle - 26, y + 140, 106, 18)) return false;
                ask(Action.CREATE, name.getValue(), 0, 0);
                return true;
            }
            default -> {
                if (PaladiumGui.inside(mouseX, mouseY, x + 18, y + H - 36, 60, 17)) return back();
                List<FactionView.Known> all = open();
                for (int i = scroll; i < Math.min(all.size(), scroll + 7); i++) {
                    if (!PaladiumGui.inside(mouseX, mouseY, x + W - 110, y + TOP + 4 + (i - scroll) * 22, 84, 16)) continue;
                    ask(Action.JOIN, all.get(i).name(), 0, 0);
                    return true;
                }
                return false;
            }
        }
    }

    private boolean back() {
        door = Door.ASK;
        fields();
        return true;
    }

    // --- The frame and the column -------------------------------------------------------------------------------------

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        if (view == null) return;
        if (view.name().isEmpty()) {
            alone(g, x, y, mouseX, mouseY);
            return;
        }
        int row = y + SIDE_Y;
        for (Tab each : Tab.values()) {
            if (!has(each)) continue;
            boolean chosen = each == tab, over = PaladiumGui.inside(mouseX, mouseY, x + SIDE_X, row, SIDE_W, SIDE_ROW - 2);
            g.fill(x + SIDE_X, row, x + SIDE_X + SIDE_W, row + SIDE_ROW - 2, chosen ? PaladiumGui.RED : over ? LINE : PaladiumGui.PANEL);
            if (chosen) g.fill(x + SIDE_X, row, x + SIDE_X + 2, row + SIDE_ROW - 2, PaladiumGui.WHITE);
            PaladiumGui.sprite(g, each.icon, x + SIDE_X + 5, row + 2, 16, 16);
            PaladiumWidgets.fitted(g, text("tab." + each.name().toLowerCase(Locale.ROOT)), x + SIDE_X + 25, row + 7, SIDE_W - 29, chosen || over ? PaladiumGui.WHITE : PaladiumGui.MUTED);
            row += SIDE_ROW;
        }
        switch (tab) {
            case FACTION -> own(g, x + LEFT, y + TOP, mouseX, mouseY);
            case MEMBERS -> members(g, x + LEFT, y + TOP, mouseX, mouseY);
            case BANK -> bank(g, x + LEFT, y + TOP, mouseX, mouseY);
            case RANKING -> ranking(g, x + LEFT, y + TOP);
            case QUESTS -> quests(g, x + LEFT, y + TOP);
            case VILLAGE -> village(g, x + LEFT, y + TOP, mouseX, mouseY);
            case RELATIONS -> relations(g, x + LEFT, y + TOP, mouseX, mouseY);
            case LAND -> land(g, x + LEFT, y + TOP, mouseX, mouseY);
        }
    }

    // --- The faction --------------------------------------------------------------------------------------------------

    private void own(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        PaladiumGui.sprite(g, "menu/faction_banner", x, y, 76, 114);
        PaladiumGui.sprite(g, "menu/recube", x + 14, y + 16, 48, 48);
        PaladiumGui.centeredLabel(g, text("level", view.level()), x + 38, y + 74, PaladiumGui.WHITE);

        int middle = x + 86, w = WIDE - 86;
        PaladiumGui.title(g, Component.literal(view.name()), middle, y + 2, w, PaladiumGui.WHITE, 0xFF5B5B5B);
        long online = view.members().stream().filter(FactionView.Member::online).count();
        PaladiumGui.sprite(g, "menu/online", middle - 2, y + 20, 10, 10);
        PaladiumWidgets.small(g, text("online", online, view.members().size()), middle + 10, y + 22, 0.75F, 0xFF5AD401);
        int part = (w - 8) / 3;
        stat(g, "power", (int) view.power() + "", "menu/power", middle, y + 36, part);
        stat(g, "land", view.claims() + "", "menu/category", middle + part + 4, y + 36, part);
        stat(g, "members", view.members().size() + "/" + view.most(), "faction/profile", middle + 2 * part + 8, y + 36, part);
        int from = Faction.needed(view.level()), to = Faction.needed(view.level() + 1);
        boolean top = view.level() >= Faction.TOP_LEVEL;
        g.fill(middle, y + 66, middle + w, y + 79, 0xFF0C1E15);
        g.fill(middle, y + 66, middle + (top ? w : w * (view.experience() - from) / (to - from)), y + 79, 0xFF00C853);
        PaladiumGui.centeredLabel(g, Component.literal(top ? "MAX" : view.experience() - from + " / " + (to - from)), middle + w / 2.0F, y + 70, PaladiumGui.WHITE);

        g.fill(middle, y + 86, middle + w, y + 114, PaladiumGui.PANEL);
        PaladiumGui.sprite(g, "faction/home", middle + 6, y + 92, 16, 16);
        PaladiumWidgets.small(g, text("base"), middle + 28, y + 91, 0.75F, PaladiumGui.MUTED);
        g.drawString(font, view.home() ? Component.literal(view.base()) : text("no_base"), middle + 28, y + 100, view.home() ? PaladiumGui.WHITE : PaladiumGui.MUTED, false);
        button(g, text("home"), middle + w - 82, y + 92, 76, 16, mouseX, mouseY, view.home());

        int half = (WIDE - 6) / 2;
        for (int i = 0; i < 2; i++) {
            int left = x + i * (half + 6);
            PaladiumGui.label(g, text(i == 0 ? "allies" : "quests"), left + 1, y + 123, PaladiumGui.WHITE);
            g.fill(left, y + 132, left + half, y + 160, PaladiumGui.PANEL);
        }
        Component allies = view.allies().isEmpty() ? text("no_ally") : Component.literal(String.join(", ", view.allies()));
        PaladiumWidgets.smallLines(g, allies, x + 5, y + 137, half - 10, 0.8F, 2, view.allies().isEmpty() ? PaladiumGui.MUTED : SIDES[1]);
        long done = view.quests().stream().filter(quest -> quest.done() >= quest.goal()).count();
        PaladiumWidgets.small(g, text("quests.done", done, view.quests().size()), x + half + 11, y + 137, 0.8F, PaladiumGui.WHITE);
        PaladiumWidgets.bar(g, x + half + 11, y + 150, half - 10, 4, view.quests().isEmpty() ? 0 : done / (float) view.quests().size());
        button(g, text(leaving ? "sure" : "leave"), x + WIDE - 76, y + 164, 76, 15, mouseX, mouseY, true);
    }

    private void stat(GuiGraphics g, String word, String value, String icon, int x, int y, int w) {
        PaladiumWidgets.small(g, text("stat." + word), x, y, 0.7F, PaladiumGui.MUTED);
        g.fill(x, y + 8, x + w, y + 24, PaladiumGui.PANEL);
        PaladiumGui.sprite(g, icon, x + 4, y + 11, icon.equals("menu/power") ? 7 : 10, 10);
        PaladiumWidgets.fitted(g, Component.literal(value), x + 18, y + 14, w - 20, PaladiumGui.WHITE);
    }

    // --- The members --------------------------------------------------------------------------------------------------

    private static final int SEEN = 7, ROW = 22;

    /** The members, those who ask to come in, and the players of the server without a faction. */
    private List<Object> rows() {
        List<Object> rows = new ArrayList<>();
        if (officer()) rows.addAll(view.asking());
        rows.addAll(view.members());
        if (officer()) for (String guest : view.guests()) if (!view.asking().contains(guest)) rows.add(guest);
        return rows;
    }

    private void members(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        List<Object> rows = rows();
        PaladiumGui.label(g, text("members"), x + 2, y + 3, PaladiumGui.WHITE);
        Component count = text("members.count", view.members().size(), view.most(), view.members().stream().filter(FactionView.Member::online).count());
        PaladiumWidgets.small(g, count, x + WIDE - 8 - font.width(count) * 0.8F, y + 2, 0.8F, PaladiumGui.MUTED);
        for (int i = scroll; i < Math.min(rows.size(), scroll + SEEN); i++) {
            int top = y + 14 + (i - scroll) * ROW;
            boolean over = PaladiumGui.inside(mouseX, mouseY, x, top, WIDE - 6, ROW - 2);
            g.fill(x, top, x + WIDE - 6, top + ROW - 2, over ? LINE : PaladiumGui.PANEL);
            if (rows.get(i) instanceof FactionView.Member member) {
                Heads.draw(g, member.name(), x + 5, top + 4, 12);
                if (!member.online()) g.fill(x + 5, top + 4, x + 17, top + 16, 0x90101014);
                g.fill(x + 15, top + 14, x + 19, top + 18, DIM);
                g.fill(x + 16, top + 15, x + 18, top + 17, member.online() ? 0xFF5AD401 : 0xFF77777F);
                g.drawString(font, font.plainSubstrByWidth(member.name(), 92), x + 24, top + 2, member.online() ? PaladiumGui.WHITE : PaladiumGui.MUTED, false);
                if (member.rank() == LEADER) PaladiumGui.sprite(g, "faction/leader", x + 24, top + 12, 7, 6);
                Component rank = Component.translatable("faction.repalamod.rank." + Faction.Rank.values()[member.rank()].name().toLowerCase(Locale.ROOT));
                PaladiumWidgets.small(g, rank, x + (member.rank() == LEADER ? 33 : 24), top + 12, 0.7F, member.rank() == MEMBER ? PaladiumGui.MUTED : PaladiumGui.ORANGE);
                boolean raise = view.rank() == LEADER && member.rank() < LEADER;
                if (raise) PaladiumWidgets.button(g, text(member.rank() == MEMBER ? "promote" : sure.equals("+" + member.name()) ? "sure" : "crown"), x + WIDE - 178, top + 3, 58, 14, mouseX, mouseY, true, Look.GOLD);
                if (raise && member.rank() == OFFICER) button(g, text("demote"), x + WIDE - 117, top + 3, 50, 14, mouseX, mouseY, true);
                if (view.rank() > member.rank()) button(g, text(sure.equals("-" + member.name()) ? "sure" : "kick"), x + WIDE - 64, top + 3, 54, 14, mouseX, mouseY, true);
            } else {
                String guest = (String) rows.get(i);
                boolean asks = view.asking().contains(guest);
                Heads.draw(g, guest, x + 5, top + 4, 12);
                g.drawString(font, font.plainSubstrByWidth(guest, 92), x + 24, top + 2, asks ? PaladiumGui.ORANGE : PaladiumGui.SLOT_EDGE, false);
                PaladiumWidgets.small(g, text(asks ? "asks" : "free_player"), x + 24, top + 12, 0.7F, PaladiumGui.MUTED);
                PaladiumWidgets.button(g, text(asks ? "accept" : "invite"), x + WIDE - 74, top + 3, 64, 14, mouseX, mouseY, true, asks ? Look.GOLD : Look.RED);
            }
        }
        PaladiumWidgets.scrollBar(g, x + WIDE - 3, y + 14, SEEN * ROW - 2, scroll, SEEN, rows.size());
    }

    private boolean pressMembers(int x, int y, double mouseX, double mouseY) {
        List<Object> rows = rows();
        for (int i = scroll; i < Math.min(rows.size(), scroll + SEEN); i++) {
            int top = y + 17 + (i - scroll) * ROW;
            if (!PaladiumGui.inside(mouseX, mouseY, x, top, WIDE - 6, 14)) continue;
            if (!(rows.get(i) instanceof FactionView.Member member)) {
                if (mouseX < x + WIDE - 74) return false;
                ask(Action.INVITE, (String) rows.get(i), 0, 0);
                return true;
            }
            boolean raise = view.rank() == LEADER && member.rank() < LEADER;
            if (raise && PaladiumGui.inside(mouseX, mouseY, x + WIDE - 178, top, 58, 14)) {
                if (member.rank() == MEMBER) ask(Action.PROMOTE, member.name(), 0, 0);
                else if (twice("+" + member.name())) ask(Action.PROMOTE, member.name(), 1, 0);
            } else if (raise && member.rank() == OFFICER && PaladiumGui.inside(mouseX, mouseY, x + WIDE - 117, top, 50, 14)) {
                ask(Action.DEMOTE, member.name(), 0, 0);
            } else if (view.rank() > member.rank() && PaladiumGui.inside(mouseX, mouseY, x + WIDE - 64, top, 54, 14)) {
                if (twice("-" + member.name())) ask(Action.KICK, member.name(), 0, 0);
            } else {
                return false;
            }
            return true;
        }
        return false;
    }

    private boolean twice(String what) {
        boolean again = sure.equals(what);
        sure = again ? "" : what;
        return again;
    }

    // --- The bank -----------------------------------------------------------------------------------------------------

    private void bank(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        boolean typed = !amount.getValue().isEmpty(), on = economy(), may = officer();
        g.fill(x, y, x + 140, y + 112, PaladiumGui.PANEL);
        PaladiumWidgets.small(g, text("balance"), x + 8, y + 7, 0.8F, PaladiumGui.MUTED);
        PaladiumGui.title(g, on ? Economy.text(view.bank()) : Component.literal("-"), x + 8, y + 20, 124, 0xFF5AD401, 0xFF00882E);
        amount.active = on;
        PaladiumWidgets.small(g, text("owned", Economy.text(view.purse())), x + 8, y + 38, 0.7F, PaladiumGui.MUTED);
        button(g, text("deposit"), x + 8, y + 70, 60, 16, mouseX, mouseY, on && typed);
        button(g, text("withdraw"), x + 72, y + 70, 60, 16, mouseX, mouseY, on && may && typed);
        PaladiumWidgets.smallLines(g, text("bank.info"), x + 8, y + 91, 124, 0.65F, 3, PaladiumGui.MUTED);

        g.fill(x, y + 118, x + 140, y + 178, PaladiumGui.PANEL);
        PaladiumWidgets.small(g, text("chest"), x + 8, y + 124, 0.8F, PaladiumGui.MUTED);
        g.pose().pushPose();
        g.pose().translate(x + 8, y + 136, 0);
        g.pose().scale(2, 2, 1);
        g.renderItem(new ItemStack(Items.CHEST), 0, 0);
        g.pose().popPose();
        button(g, text("open"), x + 52, y + 144, 80, 18, mouseX, mouseY, true);

        int left = x + 146, w = WIDE - 146;
        g.fill(left, y, left + w, y + 178, PaladiumGui.PANEL);
        PaladiumWidgets.small(g, text("movements"), left + 8, y + 7, 0.8F, PaladiumGui.MUTED);
        if (view.movements().isEmpty()) PaladiumWidgets.small(g, text("no_movement"), left + 8, y + 24, 0.8F, PaladiumGui.MUTED);
        for (int i = 0; i < Math.min(10, view.movements().size()); i++) {
            Faction.Movement movement = view.movements().get(i);
            int row = y + 20 + i * 15;
            boolean in = movement.amount() > 0;
            g.fill(left + 5, row, left + w - 5, row + 13, i % 2 == 0 ? DIM : 0xFF202026);
            PaladiumGui.sprite(g, in ? "faction/deposit" : "faction/withdraw", left + 8, row + 3, 7, 7);
            Component sum = Component.literal((in ? "+" : "-") + Economy.text(Math.abs(movement.amount())).getString());
            float width = font.width(sum) * 0.75F;
            PaladiumWidgets.small(g, Component.literal(font.plainSubstrByWidth(movement.name(), (int) ((w - 36 - width) / 0.75F))), left + 19, row + 4, 0.75F, PaladiumGui.WHITE);
            PaladiumWidgets.small(g, sum, left + w - 9 - width, row + 4, 0.75F, in ? 0xFF5AD401 : 0xFFEF3926);
        }
    }

    private static boolean economy() {
        return Profiles.current().is(Toggle.ECONOMY);
    }

    // --- The ranking --------------------------------------------------------------------------------------------------

    private static final int BEST = 9;

    private void ranking(GuiGraphics g, int x, int y) {
        PaladiumGui.label(g, text("strongest"), x + 2, y + 3, PaladiumGui.WHITE);
        float[] columns = {WIDE - 130, WIDE - 88, WIDE - 50, WIDE - 12};
        String[] words = {"level", "power", "land", "members"};
        for (int i = 0; i < 4; i++) {
            Component word = text("column." + words[i]);
            PaladiumWidgets.small(g, word, x + columns[i] - font.width(word) * 0.65F, y + 4, 0.65F, PaladiumGui.MUTED);
        }
        List<FactionView.Known> all = view.strongest();
        for (int i = scroll; i < Math.min(all.size(), scroll + BEST); i++) {
            FactionView.Known known = all.get(i);
            boolean mine = known.name().equals(view.name());
            int row = y + 14 + (i - scroll) * 18;
            g.fill(x, row, x + WIDE - 6, row + 17, mine ? 0xFF40404D : i % 2 == 0 ? 0xFF232228 : PaladiumGui.PANEL);
            if (i < LEAGUES.length) PaladiumGui.sprite(g, "faction/" + LEAGUES[i], x + 3, row, 17, 17);
            else g.drawCenteredString(font, String.valueOf(i + 1), x + 11, row + 5, PaladiumGui.MUTED);
            Heads.draw(g, known.leader(), x + 25, row + 3, 10);
            g.drawString(font, font.plainSubstrByWidth(known.name(), 96), x + 40, row + 5, mine ? PaladiumGui.ORANGE : PaladiumGui.WHITE, false);
            String[] values = {String.valueOf(known.level()), String.valueOf((int) known.power()), String.valueOf(known.claims()), known.members() + "/" + known.most()};
            for (int j = 0; j < 4; j++) PaladiumWidgets.small(g, Component.literal(values[j]), x + columns[j] - font.width(values[j]) * 0.8F, row + 6, 0.8F, j == 1 ? 0xFFFFB800 : PaladiumGui.SLOT_EDGE);
        }
        PaladiumWidgets.scrollBar(g, x + WIDE - 3, y + 14, BEST * 18 - 1, scroll, BEST, all.size());
    }

    // --- The quests ---------------------------------------------------------------------------------------------------

    private void quests(GuiGraphics g, int x, int y) {
        PaladiumGui.label(g, text("quests"), x + 2, y + 3, PaladiumGui.WHITE);
        long left = Math.max(0, view.left() - (System.currentTimeMillis() - receivedAt) / 1000);
        Component wait = text("quests.next", left / 86400, left / 3600 % 24);
        PaladiumWidgets.small(g, wait, x + WIDE - 2 - font.width(wait) * 0.8F, y + 2, 0.8F, PaladiumGui.MUTED);
        int market = view.village()[Village.MARKET.ordinal()];
        for (int i = 0; i < view.quests().size(); i++) {
            FactionView.Quest quest = view.quests().get(i);
            int row = y + 16 + i * 47, done = Math.min(quest.done(), quest.goal());
            boolean finished = done == quest.goal();
            g.fill(x, row, x + WIDE, row + 43, PaladiumGui.PANEL);
            PaladiumGui.outline(g, x, row, WIDE, 43, finished ? PaladiumGui.GREEN : PaladiumGui.EDGE);
            PaladiumGui.slot(g, x + 8, row + 12);
            g.renderItem(new ItemStack(QuestScreen.icon(quest.kind())), x + 9, row + 13);
            g.drawString(font, font.plainSubstrByWidth(Component.translatable("contract.repalamod." + quest.kind().id(), quest.goal()).getString(), WIDE - 44), x + 34, row + 7, finished ? PaladiumGui.MUTED : PaladiumGui.WHITE, false);
            PaladiumWidgets.bar(g, x + 34, row + 20, WIDE - 44, 5, done / (float) quest.goal());
            PaladiumWidgets.small(g, Component.literal(done + " / " + quest.goal()), x + 34, row + 30, 0.8F, finished ? PaladiumGui.GREEN : PaladiumGui.MUTED);
            Component pay = Component.literal((economy() ? Economy.text(FactionQuests.money(i, market)).getString() + "  +  " : "") + FactionQuests.EXPERIENCE[i] + " XP");
            PaladiumWidgets.small(g, pay, x + WIDE - 10 - font.width(pay) * 0.8F, row + 30, 0.8F, 0xFF5AD401);
        }
        PaladiumWidgets.smallLines(g, text("quests.info"), x + 2, y + 160, WIDE - 4, 0.75F, 2, PaladiumGui.MUTED);
    }

    // --- The village --------------------------------------------------------------------------------------------------

    private void village(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        PaladiumGui.label(g, text("tab.village"), x + 2, y + 3, PaladiumGui.WHITE);
        Component purse = economy() ? text("bank", Economy.text(view.bank())) : text("level", view.level());
        PaladiumWidgets.small(g, purse, x + WIDE - 2 - font.width(purse) * 0.8F, y + 2, 0.8F, 0xFF5AD401);
        for (Village building : Village.values()) {
            int i = building.ordinal(), row = y + 14 + i * 33, level = view.village()[i];
            g.fill(x, row, x + WIDE, row + 31, PaladiumGui.PANEL);
            g.fill(x + 5, row + 4, x + 28, row + 27, DIM);
            PaladiumGui.sprite(g, "faction/" + BUILDINGS[i], x + 8, row + 7, 16, 16);
            g.drawString(font, Component.translatable("village.repalamod." + building.id()), x + 34, row + 4, PaladiumGui.WHITE, false);
            for (int step = 0; step < Village.TOP; step++) g.fill(x + 34 + step * 13, row + 14, x + 45 + step * 13, row + 17, step < level ? PaladiumGui.ORANGE : 0xFF3A3A44);
            float gain = building == Village.PORTAL ? level / 2.0F : building.gain * level;
            PaladiumWidgets.small(g, Component.translatable("village.repalamod." + building.id() + ".info", gain == (int) gain ? String.valueOf((int) gain) : String.valueOf(gain)), x + 34, row + 21, 0.7F, PaladiumGui.MUTED);
            boolean top = level >= Village.TOP, ready = !top && view.level() >= Village.needed(level);
            Component word = top ? text("village.top") : !ready ? text("village.needs", Village.needed(level)) : economy() ? Economy.text(Village.cost(level)) : text("village.build");
            PaladiumWidgets.button(g, word, x + WIDE - 86, row + 7, 80, 17, mouseX, mouseY, ready && officer() && (!economy() || view.bank() >= Village.cost(level)), Look.GOLD);
        }
    }

    // --- The others ---------------------------------------------------------------------------------------------------

    /** The allies first, then the strongest of the others. */
    private List<String> known() {
        List<String> names = new ArrayList<>(view.allies());
        for (FactionView.Known known : view.strongest()) if (!known.name().equals(view.name()) && !names.contains(known.name())) names.add(known.name());
        return names;
    }

    private void relations(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        List<String> names = known();
        PaladiumGui.label(g, text("tab.relations"), x + 2, y + 3, PaladiumGui.WHITE);
        if (names.isEmpty()) g.drawString(font, text("none"), x + 4, y + 20, PaladiumGui.MUTED, false);
        for (int i = scroll; i < Math.min(names.size(), scroll + SEEN); i++) {
            int row = y + 14 + (i - scroll) * ROW;
            boolean ally = view.allies().contains(names.get(i));
            g.fill(x, row, x + WIDE - 6, row + ROW - 2, PaladiumGui.PANEL);
            g.fill(x, row, x + 3, row + ROW - 2, ally ? SIDES[1] : SIDES[2]);
            g.drawString(font, names.get(i), x + 10, row + 6, PaladiumGui.WHITE, false);
            PaladiumWidgets.small(g, text(ally ? "ally" : "neutral"), x + 128, row + 7, 0.8F, ally ? SIDES[1] : PaladiumGui.MUTED);
            button(g, text(ally ? "break" : "propose"), x + WIDE - 88, row + 3, 78, 14, mouseX, mouseY, officer());
        }
        PaladiumWidgets.scrollBar(g, x + WIDE - 3, y + 14, SEEN * ROW - 2, scroll, SEEN, names.size());
    }

    private void land(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int side = FactionView.SIDE, right = x + side * CELL + 12, w = WIDE - side * CELL - 12;
        g.fill(x, y, x + side * CELL + 3, y + side * CELL + 3, PaladiumGui.EDGE);
        for (int i = 0; i < side * side; i++) {
            int cellX = x + 2 + i % side * CELL, cellY = y + 2 + i / side * CELL, owner = view.land()[i];
            g.fill(cellX, cellY, cellX + CELL - 1, cellY + CELL - 1, owner == 0 ? PaladiumGui.SLOT : SIDES[view.owners().get(owner - 1).side()]);
            if (i == side * side / 2) Heads.draw(g, minecraft.player.getGameProfile().getName(), cellX + 1, cellY + 1, 9);
            if (PaladiumGui.inside(mouseX, mouseY, cellX, cellY, CELL, CELL)) PaladiumGui.outline(g, cellX - 1, cellY - 1, CELL + 1, CELL + 1, PaladiumGui.WHITE);
        }
        String[] legend = {"ours", "ally", "enemy"};
        for (int i = 0; i < legend.length; i++) {
            g.fill(right, y + 2 + i * 14, right + 9, y + 11 + i * 14, SIDES[i]);
            PaladiumWidgets.small(g, text("land." + legend[i]), right + 14, y + 3 + i * 14, 0.85F, PaladiumGui.WHITE);
        }
        PaladiumWidgets.small(g, text("land.count", view.claims(), (int) view.power()), right, y + 48, 0.85F, PaladiumGui.ORANGE);
        PaladiumWidgets.smallLines(g, text("land.info"), right, y + 62, w, 0.8F, 8, PaladiumGui.MUTED);
        button(g, text("set_home"), right, y + side * CELL - 14, w, 17, mouseX, mouseY, officer());
        int over = cell(x, y, mouseX, mouseY);
        if (over < 0) return;
        int owner = view.land()[over];
        g.renderTooltip(font, owner == 0 ? text(officer() ? "claim" : "free") : Component.literal(view.owners().get(owner - 1).name()), mouseX, mouseY);
    }

    private static int cell(int x, int y, double mouseX, double mouseY) {
        int side = FactionView.SIDE;
        return PaladiumGui.inside(mouseX, mouseY, x + 2, y + 2, side * CELL, side * CELL) ? (int) (mouseX - x - 2) / CELL + (int) (mouseY - y - 2) / CELL * side : -1;
    }

    // --- Clicks -------------------------------------------------------------------------------------------------------

    @Override
    protected boolean press(int windowX, int windowY, double mouseX, double mouseY) {
        if (view == null) return false;
        if (view.name().isEmpty()) return pressAlone(windowX, windowY, mouseX, mouseY);
        boolean wasLeaving = leaving;
        leaving = false;
        int row = windowY + SIDE_Y, x = windowX + LEFT, y = windowY + TOP;
        for (Tab each : Tab.values()) {
            if (!has(each)) continue;
            if (PaladiumGui.inside(mouseX, mouseY, windowX + SIDE_X, row, SIDE_W, SIDE_ROW - 2)) {
                tab = each;
                scroll = 0;
                sure = "";
                message = Component.empty();
                fields();
                ask(Action.SHOW, "", 0, 0);
                return true;
            }
            row += SIDE_ROW;
        }
        return switch (tab) {
            case FACTION -> {
                if (view.home() && PaladiumGui.inside(mouseX, mouseY, x + WIDE - 82, y + 92, 76, 16)) {
                    minecraft.player.connection.sendCommand("f home");
                    onClose();
                } else if (PaladiumGui.inside(mouseX, mouseY, x + WIDE - 76, y + 164, 76, 15)) {
                    if (wasLeaving) ask(Action.LEAVE, "", 0, 0);
                    else leaving = true;
                } else {
                    yield false;
                }
                yield true;
            }
            case MEMBERS -> pressMembers(x, y, mouseX, mouseY);
            case BANK -> {
                if (PaladiumGui.inside(mouseX, mouseY, x + 52, y + 144, 80, 18)) {
                    minecraft.player.connection.sendCommand("f chest");
                    onClose();
                    yield true;
                }
                boolean deposit = PaladiumGui.inside(mouseX, mouseY, x + 8, y + 70, 60, 16), withdraw = officer() && PaladiumGui.inside(mouseX, mouseY, x + 72, y + 70, 60, 16);
                if (!deposit && !withdraw || amount.getValue().isEmpty() || !economy()) yield false;
                ask(deposit ? Action.SELL : Action.TAKE, "", Long.parseLong(amount.getValue()), 0);
                amount.setValue("");
                yield true;
            }
            case VILLAGE -> {
                for (Village building : Village.values()) {
                    int level = view.village()[building.ordinal()];
                    if (!officer() || level >= Village.TOP || !PaladiumGui.inside(mouseX, mouseY, x + WIDE - 86, y + 21 + building.ordinal() * 33, 80, 17)) continue;
                    ask(Action.BUY, "", building.ordinal(), 0);
                    yield true;
                }
                yield false;
            }
            case RELATIONS -> {
                List<String> names = known();
                for (int i = scroll; officer() && i < Math.min(names.size(), scroll + SEEN); i++) {
                    if (!PaladiumGui.inside(mouseX, mouseY, x + WIDE - 88, y + 17 + (i - scroll) * ROW, 78, 14)) continue;
                    ask(view.allies().contains(names.get(i)) ? Action.NEUTRAL : Action.ALLY, names.get(i), 0, 0);
                    yield true;
                }
                yield false;
            }
            case LAND -> {
                int side = FactionView.SIDE, right = x + side * CELL + 12, cell = cell(x, y, mouseX, mouseY);
                if (!officer()) yield false;
                if (PaladiumGui.inside(mouseX, mouseY, right, y + side * CELL - 14, WIDE - side * CELL - 12, 17)) {
                    ask(Action.SET_HOME, "", 0, 0);
                    yield true;
                }
                if (cell < 0) yield false;
                int owner = view.land()[cell];
                boolean ours = owner > 0 && view.owners().get(owner - 1).side() == 0;
                ask(ours ? Action.UNCLAIM : Action.CLAIM, "", cell % side - FactionView.REACH, cell / side - FactionView.REACH);
                yield true;
            }
            default -> false;
        };
    }

    @Override
    protected void wheel(double mouseX, double mouseY, int way) {
        if (view == null) return;
        int all = 0, seen = SEEN;
        if (view.name().isEmpty()) {
            if (door == Door.JOIN) all = view.strongest().size();
        } else {
            switch (tab) {
                case RELATIONS -> all = known().size();
                case MEMBERS -> all = rows().size();
                case RANKING -> {
                    all = view.strongest().size();
                    seen = BEST;
                }
                default -> {}
            }
        }
        scroll = Math.max(0, Math.min(Math.max(0, all - seen), scroll + way));
    }
}
