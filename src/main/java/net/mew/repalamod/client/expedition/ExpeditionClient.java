package net.mew.repalamod.client.expedition;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModSounds;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.expedition.ExpeditionNetwork;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.State;
import net.mew.repalamod.content.expedition.Rank;
import net.mew.repalamod.content.expedition.RoomKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import org.jetbrains.annotations.Nullable;

/** The panel in the corner during an expedition, and the door to its screens. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID, value = Dist.CLIENT)
public final class ExpeditionClient {
    private static final int WIDTH = 132, WIDE = 184, NODE = 18;
    /** The music starts on the steps. */
    private static final double NEAR = 8;
    private static State state = State.NONE;
    /** Of the dungeons, instead of the one of the game. */
    @Nullable
    private static SoundInstance music;
    /** Ticks since the player was last seen in a hall whose doors are open. */
    private static int since = 1000;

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

    static int color(BossKind dungeon) {
        return dungeon.job() == null ? PaladiumGui.RED : dungeon.job().color | 0xFF000000;
    }

    /** As "Nimbria - Small", or only the first word when the world has one size. */
    static Component name(BossKind dungeon, int size) {
        Component name = Component.translatable("dungeon.repalamod." + dungeon.id());
        return Profiles.current().is(Toggle.GRADUAL_DUNGEONS) ? Component.translatable("dungeon.repalamod.name", name, Component.translatable("dungeon.repalamod.size." + size)) : name;
    }

    /** The music of the fights, the one of a quiet hall, or none. */
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        since++;
        SoundEvent wanted = minecraft.level == null ? null : state.total() > 0 ? ModSounds.DUNGEON_ROOM_MUSIC.get() : since < 40 || minecraft.screen instanceof ExpeditionLobbyScreen ? ModSounds.DUNGEON_HUB_MUSIC.get() : null;
        if (music != null && (wanted == null || !music.getLocation().equals(wanted.getLocation()))) {
            minecraft.getSoundManager().stop(music);
            music = null;
        }
        if (wanted == null) return;
        minecraft.getMusicManager().stopPlaying();
        if (music != null) return;
        music = new SimpleSoundInstance(wanted.getLocation(), SoundSource.AMBIENT, 0.9F, 1.0F, SoundInstance.createUnseededRandom(), true, 0, SoundInstance.Attenuation.NONE, 0.0D, 0.0D, 0.0D, true);
        minecraft.getSoundManager().play(music);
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
        int w = state.total() > 8 ? WIDE : WIDTH;
        var lines = minecraft.font.split(goal, w - 14);
        int x = 4, y = 4, h = 62 + 10 * lines.size();
        g.fill(x, y, x + w, y + h, 0xD0000000 | PaladiumGui.BACKGROUND & 0xFFFFFF);
        PaladiumGui.outline(g, x, y, w, h, PaladiumGui.EDGE);
        BossKind dungeon = BossKind.GUARDIANS.get(Math.floorMod(state.dungeon(), BossKind.GUARDIANS.size()));
        g.fill(x, y, x + 2, y + h, color(dungeon));
        PaladiumGui.label(g, name(dungeon, state.size()), x + 7, y + 6, PaladiumGui.WHITE);
        y += 12;
        g.fill(x + 12, y + 13, x + w - 12, y + 14, PaladiumGui.EDGE);
        int node = state.total() > 6 ? 14 : NODE;
        for (int i = 0; i < state.total(); i++) {
            boolean known = i < state.rooms().length;
            RoomKind kind = known ? RoomKind.values()[state.rooms()[i]] : i == state.total() - 1 ? RoomKind.BOSS : null;
            room(g, kind, x + 6 + i * (w - 12 - node) / (state.total() - 1), y + 4 + (NODE - node) / 2, node, i == state.rooms().length - 1);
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
            ExpeditionNetwork.onSite = site -> {
                Player player = Minecraft.getInstance().player;
                if (player != null && (site.first().inside().inflate(NEAR).contains(player.position()) || site.inside(player.position()))) since = 0;
            };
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
