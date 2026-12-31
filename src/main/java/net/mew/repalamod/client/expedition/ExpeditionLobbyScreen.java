package net.mew.repalamod.client.expedition;

import net.mew.repalamod.RepalamodMod;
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

/** The team on the left, the difficulty on the right. */
public class ExpeditionLobbyScreen extends Screen {
    private static final int WIDTH = 330, HEIGHT = 206, LEFT = 20, ROW = 24, RIGHT = 160, STEP = 38;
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

        PaladiumGui.label(g, Component.translatable("screen.repalamod.expedition.difficulty"), x + RIGHT, y + 42, PaladiumGui.WHITE);
        for (int i = 1; i <= ExpeditionRun.DIFFICULTIES; i++) difficulty(g, i, x + RIGHT + (i - 1) * STEP, y + 54, mouseX, mouseY);
        int line = y + 116;
        for (FormattedCharSequence part : font.split(Component.translatable("screen.repalamod.expedition.info", new ItemStack(ExpeditionLobbies.key(lobby.difficulty())).getHoverName()), WIDTH - RIGHT - 20)) {
            g.drawString(font, part, x + RIGHT, line, 0xFFC8C8D0, false);
            line += 10;
        }
        ExpeditionClient.button(g, Component.translatable(leader() ? "screen.repalamod.expedition.start" : "screen.repalamod.expedition.wait"), x + RIGHT, y + 168, WIDTH - RIGHT - 20, 20, overStart(mouseX, mouseY), leader());
        super.render(g, mouseX, mouseY, partialTick);
        for (int i = 1; i <= ExpeditionRun.DIFFICULTIES; i++) {
            if (!over(mouseX, mouseY, x + RIGHT + (i - 1) * STEP, y + 54, 32, 32)) continue;
            int best = lobby.ranks()[i - 1];
            Component text = i > lobby.unlocked() ? Component.translatable("screen.repalamod.expedition.locked") : best >= 0 ? Component.translatable("screen.repalamod.expedition.best", Rank.values()[best].id().replace("_plus", "+").toUpperCase())
                    : Component.translatable("screen.repalamod.expedition.new");
            g.renderTooltip(font, text, mouseX, mouseY);
        }
    }

    private boolean overStart(double mouseX, double mouseY) {
        return over(mouseX, mouseY, left() + RIGHT, top() + 168, WIDTH - RIGHT - 20, 20);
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
        g.drawString(font, font.plainSubstrByWidth(lobby.members().get(i), 76), x + 24, y + 6, PaladiumGui.WHITE, false);
        if (i > 0 && leader()) ExpeditionClient.sprite(g, "kick", x + 105, y + 5, over(mouseX, mouseY, x + 103, y + 3, 14, 14) ? 11 : 10, over(mouseX, mouseY, x + 103, y + 3, 14, 14) ? 11 : 10);
    }

    private void difficulty(GuiGraphics g, int i, int x, int y, int mouseX, int mouseY) {
        boolean open = i <= lobby.unlocked(), chosen = i == lobby.difficulty();
        ExpeditionClient.sprite(g, chosen ? "level_selected" : "level", x, y, 32, 32);
        if (!open) ExpeditionClient.sprite(g, "lock", x + 11, y + 10, 10, 12);
        else g.renderItem(new ItemStack(ExpeditionLobbies.key(i)), x + 8, y + 8);
        int best = lobby.ranks()[i - 1];
        if (best >= 0) ExpeditionClient.sprite(g, "rank_" + Rank.values()[best].id(), x + 8, y + 36, 16, 16);
        else PaladiumGui.centeredLabel(g, Component.literal("-"), x + 16, y + 40, PaladiumGui.DIM);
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
        for (int i = 1; i <= Math.min(lobby.unlocked(), ExpeditionRun.DIFFICULTIES); i++) if (over(mouseX, mouseY, x + RIGHT + (i - 1) * STEP, y + 54, 32, 32)) send(Click.DIFFICULTY, i);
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
}
