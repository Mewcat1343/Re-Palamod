package net.mew.repalamod.client.expedition;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.gui.InterfaceSize;
import net.mew.repalamod.client.gui.PaladiumWidgets;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.expedition.ExpeditionLobbies;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.Click;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.Lobby;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.LobbyClick;
import net.mew.repalamod.content.expedition.ExpeditionRun;
import net.mew.repalamod.content.expedition.Rank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** The team on the left, the dungeon and its size on the right. */
public class ExpeditionLobbyScreen extends Screen implements InterfaceSize.Sized {
    private static final int WIDTH = 362, HEIGHT = 226, LEFT = 20, ROW = 24, RIGHT = 162, STEP = 46, SIZES = 126, START = 196;
    private Lobby lobby;
    /** The server already knows that this player is out. */
    private boolean out;

    public ExpeditionLobbyScreen(Lobby lobby) {
        super(Component.translatable("screen.repalamod.expedition"));
        this.lobby = lobby;
    }

    static void receive(Lobby message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (message.members().isEmpty()) {
            if (minecraft.screen instanceof ExpeditionLobbyScreen screen) {
                screen.out = true;
                screen.onClose();
            }
        } else if (minecraft.screen instanceof ExpeditionLobbyScreen screen) {
            screen.lobby = message;
        } else {
            minecraft.setScreen(new ExpeditionLobbyScreen(message));
        }
    }

    private void send(Click click, int value) {
        ExpeditionClient.click();
        RepalamodMod.PACKET_HANDLER.sendToServer(new LobbyClick(lobby.gate(), click, value));
    }

    private boolean leader() {
        return lobby.self() == 0;
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return Math.max(0, (height - HEIGHT) / 2);
    }

    private static boolean over(double mouseX, double mouseY, int x, int y, int w, int h) {
        return PaladiumGui.inside(mouseX, mouseY, x, y, w, h);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int x = left(), y = top();
        PaladiumGui.frame(g, x, y, WIDTH, HEIGHT);
        PaladiumGui.title(g, title, x + 21, y + 15, WIDTH - 60);
        PaladiumGui.closeButton(g, x + WIDTH - 27, y + 17, over(mouseX, mouseY, x + WIDTH - 27, y + 17, PaladiumGui.CLOSE_SIZE, PaladiumGui.CLOSE_SIZE));

        PaladiumGui.label(g, Component.translatable("screen.repalamod.expedition.team", lobby.members().size(), ExpeditionLobbies.MAX_TEAM), x + LEFT, y + 42, PaladiumGui.WHITE);
        for (int i = 0; i < ExpeditionLobbies.MAX_TEAM; i++) member(g, i, x + LEFT, y + 54 + i * ROW, mouseX, mouseY);
        boolean overLock = over(mouseX, mouseY, x + LEFT, y + 156, 120, 16);
        g.fill(x + LEFT, y + 156, x + LEFT + 120, y + 172, PaladiumGui.PANEL);
        PaladiumGui.outline(g, x + LEFT, y + 156, 120, 16, leader() && overLock ? PaladiumGui.WHITE : PaladiumGui.EDGE);
        ExpeditionClient.sprite(g, lobby.closed() ? "closed" : "open", x + LEFT + 5, y + 159, lobby.closed() ? 8 : 10, 10);
        PaladiumGui.label(g, Component.translatable(lobby.closed() ? "screen.repalamod.expedition.closed" : "screen.repalamod.expedition.open"), x + LEFT + 20, y + 163, PaladiumGui.MUTED);

        PaladiumGui.label(g, Component.translatable("screen.repalamod.expedition.dungeon"), x + RIGHT, y + 42, PaladiumGui.WHITE);
        for (int i = 0; i < BossKind.GUARDIANS.size(); i++) dungeon(g, i, x + RIGHT + i * STEP, y + 52, mouseX, mouseY);
        BossKind kind = lobby.kind();
        PaladiumGui.label(g, Component.translatable("dungeon.repalamod.of", Component.translatable("dungeon.repalamod." + kind.id()), Component.translatable("job.repalamod." + kind.job().id())), x + RIGHT, y + 95, ExpeditionClient.color(kind));
        boolean sized = Profiles.current().is(Toggle.GRADUAL_DUNGEONS);
        if (sized) {
            PaladiumGui.label(g, Component.translatable("screen.repalamod.expedition.size"), x + RIGHT, y + 114, PaladiumGui.WHITE);
            for (int i = 1; i <= ExpeditionRun.DIFFICULTIES; i++) size(g, i, x + RIGHT + (i - 1) * STEP, y + SIZES, mouseX, mouseY);
        }
        boolean safe = (lobby.ready()[lobby.self()] & 1) != 0, bag = (lobby.ready()[lobby.self()] & 2) != 0;
        Component text = !safe ? Component.translatable("screen.repalamod.expedition.unsafe") : !bag ? Component.translatable("screen.repalamod.expedition.no_bag")
                : Component.translatable("screen.repalamod.expedition.info", ExpeditionRun.rooms(lobby.difficulty()), new ItemStack(ExpeditionLobbies.key(kind)).getHoverName());
        int line = y + (sized ? 163 : 116);
        for (FormattedCharSequence part : font.split(text, WIDTH - RIGHT - 18)) {
            g.drawString(font, part, x + RIGHT, line, safe && bag ? 0xFFC8C8D0 : 0xFFFF7A6A, false);
            line += 10;
        }
        ExpeditionClient.button(g, Component.translatable(leader() ? "screen.repalamod.expedition.start" : "screen.repalamod.expedition.wait"), x + RIGHT, y + START, WIDTH - RIGHT - 20, 18, overStart(mouseX, mouseY), leader());
        super.render(g, mouseX, mouseY, partialTick);
        for (int i = 0; i < BossKind.GUARDIANS.size(); i++) if (over(mouseX, mouseY, x + RIGHT + i * STEP, y + 52, 38, 38)) g.renderTooltip(font, Component.translatable("dungeon.repalamod." + BossKind.GUARDIANS.get(i).id()), mouseX, mouseY);
        for (int i = 0; i < lobby.members().size(); i++) {
            if (over(mouseX, mouseY, x + LEFT + 74, y + 55 + i * ROW, 16, 18)) g.renderTooltip(font, Component.translatable((lobby.ready()[i] & 1) != 0 ? "screen.repalamod.expedition.has_gear" : "screen.repalamod.expedition.needs_gear"), mouseX, mouseY);
            else if (over(mouseX, mouseY, x + LEFT + 90, y + 55 + i * ROW, 14, 18)) g.renderTooltip(font, Component.translatable((lobby.ready()[i] & 2) != 0 ? "screen.repalamod.expedition.has_bag" : "screen.repalamod.expedition.needs_bag"), mouseX, mouseY);
        }
        for (int i = 1; sized && i <= ExpeditionRun.DIFFICULTIES; i++) {
            if (!over(mouseX, mouseY, x + RIGHT + (i - 1) * STEP, y + SIZES, 42, 28)) continue;
            int best = lobby.rank(i);
            Component tip = i > lobby.unlocked() ? Component.translatable("screen.repalamod.expedition.locked") : best >= 0 ? Component.translatable("screen.repalamod.expedition.best", Rank.values()[best].id().replace("_plus", "+").toUpperCase())
                    : Component.translatable("screen.repalamod.expedition.new");
            g.renderTooltip(font, tip, mouseX, mouseY);
        }
    }

    private boolean overStart(double mouseX, double mouseY) {
        return over(mouseX, mouseY, left() + RIGHT, top() + START, WIDTH - RIGHT - 20, 18);
    }

    private void member(GuiGraphics g, int i, int x, int y, int mouseX, int mouseY) {
        boolean there = i < lobby.members().size();
        g.fill(x, y, x + 120, y + ROW - 4, there ? PaladiumGui.PANEL : 0x40000000);
        PaladiumGui.outline(g, x, y, 120, ROW - 4, i == lobby.self() ? PaladiumGui.RED : PaladiumGui.EDGE);
        if (!there) {
            PaladiumGui.label(g, Component.translatable("screen.repalamod.expedition.free"), x + 24, y + 9, PaladiumGui.DIM);
            return;
        }
        if (i == 0) ExpeditionClient.sprite(g, "crown", x + 6, y + 5, 10, 10);
        g.drawString(font, font.plainSubstrByWidth(lobby.members().get(i), 50), x + 20, y + 6, PaladiumGui.WHITE, false);
        ready(g, new ItemStack(ModItems.INVOKER_STONE.get()), (lobby.ready()[i] & 1) != 0, x + 74, y + 4);
        ready(g, new ItemStack(ModItems.DUNGEON_LEATHER_BACKPACK.get()), (lobby.ready()[i] & 2) != 0, x + 89, y + 4);
        if (i > 0 && leader()) ExpeditionClient.sprite(g, "kick", x + 105, y + 5, over(mouseX, mouseY, x + 103, y + 3, 14, 14) ? 11 : 10, over(mouseX, mouseY, x + 103, y + 3, 14, 14) ? 11 : 10);
    }

    /** Small, and struck out when it is missing. */
    private static void ready(GuiGraphics g, ItemStack stack, boolean there, int x, int y) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.75F, 0.75F, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
        if (there) return;
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(x, y, x + 12, y + 12, 0xA0101014);
        ExpeditionClient.sprite(g, "kick", x + 2, y + 2, 8, 8);
        g.pose().popPose();
    }

    private void dungeon(GuiGraphics g, int i, int x, int y, int mouseX, int mouseY) {
        boolean chosen = i == lobby.dungeon(), open = chosen || (lobby.choice() & 1) != 0;
        ExpeditionClient.sprite(g, chosen ? "level_selected" : "level", x, y, 38, 38);
        ExpeditionCardsScreen.item(g, new ItemStack(ExpeditionLobbies.key(BossKind.GUARDIANS.get(i))), x + 19, y + 19, over(mouseX, mouseY, x, y, 38, 38) && open ? 1.6F : 1.4F);
        if (open) return;
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(x + 3, y + 3, x + 35, y + 35, 0xB0101014);
        g.pose().popPose();
    }

    private void size(GuiGraphics g, int i, int x, int y, int mouseX, int mouseY) {
        boolean open = i <= lobby.unlocked() && ((lobby.choice() & 2) != 0 || i == lobby.difficulty()), chosen = i == lobby.difficulty();
        g.fill(x, y, x + 42, y + 28, chosen ? PaladiumGui.RED : PaladiumGui.PANEL);
        PaladiumGui.outline(g, x, y, 42, 28, open && over(mouseX, mouseY, x, y, 42, 28) ? PaladiumGui.WHITE : chosen ? PaladiumGui.DARK_RED : PaladiumGui.EDGE);
        Component name = Component.translatable("dungeon.repalamod.size." + i);
        PaladiumWidgets.fitted(g, name, x + 21 - Math.min(38, PaladiumGui.labelWidth(name)) / 2.0F, y + 5, 38, open ? PaladiumGui.WHITE : PaladiumGui.DIM);
        int best = lobby.rank(i);
        if (!open) ExpeditionClient.sprite(g, "lock", x + 17, y + 14, 8, 10);
        else if (best >= 0) ExpeditionClient.sprite(g, "rank_" + Rank.values()[best].id(), x + 15, y + 13, 12, 12);
        else PaladiumGui.centeredLabel(g, Component.literal("-"), x + 21, y + 18, PaladiumGui.MUTED);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int x = left(), y = top();
        if (over(mouseX, mouseY, x + WIDTH - 27, y + 17, PaladiumGui.CLOSE_SIZE, PaladiumGui.CLOSE_SIZE)) {
            ExpeditionClient.click();
            onClose();
            return true;
        }
        if (!leader()) return super.mouseClicked(mouseX, mouseY, button);
        if (over(mouseX, mouseY, x + LEFT, y + 156, 120, 16)) send(Click.CLOSED, 0);
        else if (overStart(mouseX, mouseY)) send(Click.START, 0);
        if ((lobby.choice() & 1) != 0) for (int i = 0; i < BossKind.GUARDIANS.size(); i++) if (over(mouseX, mouseY, x + RIGHT + i * STEP, y + 52, 38, 38)) send(Click.DUNGEON, i);
        if ((lobby.choice() & 2) != 0) for (int i = 1; i <= Math.min(lobby.unlocked(), ExpeditionRun.DIFFICULTIES); i++) if (over(mouseX, mouseY, x + RIGHT + (i - 1) * STEP, y + SIZES, 42, 28)) send(Click.DIFFICULTY, i);
        for (int i = 1; i < lobby.members().size(); i++) if (over(mouseX, mouseY, x + LEFT + 103, y + 54 + i * ROW + 3, 14, 14)) send(Click.KICK, i);
        return true;
    }

    @Override
    public void removed() {
        if (!out && minecraft.getConnection() != null) RepalamodMod.PACKET_HANDLER.sendToServer(new LobbyClick(lobby.gate(), Click.LEAVE, 0));
        out = true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public int windowWidth() {
        return WIDTH;
    }

    @Override
    public int windowHeight() {
        return HEIGHT;
    }
}
