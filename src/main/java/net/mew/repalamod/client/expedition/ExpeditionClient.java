package net.mew.repalamod.client.expedition;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.expedition.ExpeditionNetwork;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.State;
import net.mew.repalamod.content.expedition.Rank;
import net.mew.repalamod.content.expedition.RoomKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** The panel in the corner during an expedition, and the door to its screens. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT)
public final class ExpeditionClient {
    private static final int WIDTH = 132, NODE = 18;
    private static State state = State.NONE;

    private ExpeditionClient() {}

    static void sprite(GuiGraphics g, String name, int x, int y, int w, int h) {
        PaladiumGui.sprite(g, "expedition/" + name, x, y, w, h);
    }

    static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    /** Red button with a centred word. */
    static void button(GuiGraphics g, Component text, int x, int y, int w, int h, boolean over, boolean active) {
        g.fill(x, y, x + w, y + h, !active ? PaladiumGui.DIM : over ? 0xFFFF5341 : PaladiumGui.RED);
        g.fill(x, y + h - 2, x + w, y + h, !active ? PaladiumGui.SLOT : PaladiumGui.DARK_RED);
        PaladiumGui.centeredLabel(g, text, x + w / 2.0F, y + (h - 8) / 2.0F + 2, active ? PaladiumGui.WHITE : PaladiumGui.MUTED);
    }

    static String time(int seconds) {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    static void room(GuiGraphics g, RoomKind kind, int x, int y, int size, boolean now) {
        sprite(g, "room_plate", x, y, size, size);
        if (now) sprite(g, "room_ring", x, y, size, size);
        if (kind != null) sprite(g, "room_" + kind.id(), x + size / 8, y + size / 8, size * 3 / 4, size * 3 / 4);
    }

    private static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (state.total() == 0 || minecraft.options.hideGui || minecraft.options.renderDebug) return;
        Component goal = Component.translatable("expedition.repalamod.goal." + state.goal(), state.count());
        var lines = minecraft.font.split(goal, WIDTH - 14);
        int x = 4, y = 4, h = 50 + 10 * lines.size();
        g.fill(x, y, x + WIDTH, y + h, 0xD0000000 | PaladiumGui.BACKGROUND & 0xFFFFFF);
        PaladiumGui.outline(g, x, y, WIDTH, h, PaladiumGui.EDGE);
        g.fill(x + 12, y + 13, x + WIDTH - 12, y + 14, PaladiumGui.EDGE);
        for (int i = 0; i < state.total(); i++) {
            boolean known = i < state.rooms().length;
            RoomKind kind = known ? RoomKind.values()[state.rooms()[i]] : i == state.total() - 1 ? RoomKind.BOSS : null;
            room(g, kind, x + 6 + i * (WIDTH - 12 - NODE) / (state.total() - 1), y + 4, NODE, i == state.rooms().length - 1);
        }
        sprite(g, "rank_" + rank(state.score()), x + 6, y + 25, 18, 18);
        PaladiumGui.label(g, Component.literal(time(state.seconds())), x + 29, y + 33, state.clock() ? PaladiumGui.WHITE : PaladiumGui.MUTED);
        // the row of hearts of the vanilla interface
        g.blit(new ResourceLocation("textures/gui/icons.png"), x + 62, y + 29, 52, 0, 9, 9);
        PaladiumGui.label(g, Component.literal("" + Math.max(0, state.lives())), x + 74, y + 33, state.lives() <= 0 ? PaladiumGui.RED : PaladiumGui.WHITE);
        sprite(g, "gem_rare", x + 90, y + 28, 11, 11);
        PaladiumGui.label(g, Component.literal("" + state.shards()), x + 104, y + 33, PaladiumGui.WHITE);
        int line = y + 47;
        for (FormattedCharSequence part : lines) {
            g.drawString(minecraft.font, part, x + 7, line, 0xFFC8C8D0, false);
            line += 10;
        }
    }

    private static String rank(int score) {
        return Rank.of(score).id();
    }

    /** Leaving a server ends everything it told. */
    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        state = State.NONE;
    }

    @Mod.EventBusSubscriber(modid = RepalamodMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            ExpeditionNetwork.onState = message -> state = message;
            ExpeditionNetwork.onLobby = ExpeditionLobbyScreen::receive;
            ExpeditionNetwork.onOffer = message -> Minecraft.getInstance().setScreen(new ExpeditionCardsScreen(message));
            ExpeditionNetwork.onResult = message -> Minecraft.getInstance().setScreen(new ExpeditionResultScreen(message));
        }

        @SubscribeEvent
        public static void onOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("expedition", ExpeditionClient::render);
        }
    }
}
