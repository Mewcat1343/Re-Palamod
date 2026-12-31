package net.mew.repalamod.profile;

import com.google.gson.JsonParseException;

import net.mew.repalamod.RepalamodMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.util.thread.EffectiveSide;
import net.minecraftforge.network.PacketDistributor;

import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Which profile applies. It is copied into the world folder the first time the world starts, and that copy decides from
 * then on. A dedicated server reads "config/repalamod-server-profile.json" for a new world only.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Profiles {
    private static final String WORLD_FILE = "repalamod-profile.json";
    private static final String SERVER_FILE = "repalamod-server-profile.json";

    /** Set by the world creation screen, used by the next new world. */
    @Nullable
    private static volatile Profile.Draft pending;
    private static volatile Profile server = Profile.CLASSIC;
    private static volatile Profile client = Profile.CLASSIC;

    /** The client puts here what depends on the settings, such as the creative tabs. */
    public static Runnable onClientChange = () -> {};

    private Profiles() {}

    public static Profile server() {
        return server;
    }

    public static Profile of(Level level) {
        return level.isClientSide ? client : server;
    }

    /** For code that knows neither the level nor the side, such as the durability of an item. */
    public static Profile current() {
        return EffectiveSide.get().isClient() ? client : server;
    }

    public static void setPending(@Nullable Profile.Draft draft) {
        pending = draft;
    }

    public static void setClient(Profile profile) {
        client = profile;
        onClientChange.run();
    }

    @SubscribeEvent
    public static void onServerStart(ServerAboutToStartEvent event) {
        MinecraftServer minecraft = event.getServer();
        Path root = minecraft.getWorldPath(LevelResource.ROOT);
        Path file = root.resolve(WORLD_FILE);
        Profile.Draft draft = pending;
        pending = null;
        if (Files.exists(file)) {
            server = read(file);
        } else {
            boolean newWorld = !Files.isDirectory(root.resolve("region"));
            if (!newWorld) server = Profile.CLASSIC;
            else if (minecraft.isDedicatedServer()) server = readServerFile();
            else server = draft == null ? Profile.CLASSIC : draft.build();
            write(file, server);
        }
        RepalamodMod.LOGGER.info("Re-Palamod profile of this world: {}", server.preset());
    }

    @SubscribeEvent
    public static void onServerStop(ServerStoppedEvent event) {
        server = Profile.CLASSIC;
    }

    /** When a player comes in, before the recipes are sent: what lists the items reads the settings at that moment. */
    @SubscribeEvent
    public static void onLogin(OnDatapackSyncEvent event) {
        ServerPlayer player = event.getPlayer();
        if (player != null) RepalamodMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), new Sync(server.toJson()));
    }

    /** Changes a live setting of a running world, for everybody. */
    public static void change(MinecraftServer minecraft, Toggle toggle, boolean on) {
        if (!toggle.isLive() || server.is(toggle) == on) return;
        // the version stays: a live setting is not part of what makes it
        server = server.draft().put(toggle, on).build();
        write(minecraft.getWorldPath(LevelResource.ROOT).resolve(WORLD_FILE), server);
        RepalamodMod.PACKET_HANDLER.send(PacketDistributor.ALL.noArg(), new Sync(server.toJson()));
        // the recipes are read again, and edited on the way
        if (toggle == Toggle.BEDROCK_CONTENT) minecraft.reloadResources(minecraft.getPackRepository().getSelectedIds());
    }

    /** From the panel of a player; the server checks who asks. */
    public static void ask(Toggle toggle, boolean on) {
        RepalamodMod.PACKET_HANDLER.sendToServer(new Change(toggle, on));
    }

    private record Change(Toggle toggle, boolean on) {
        Change(FriendlyByteBuf buffer) {
            this(buffer.readEnum(Toggle.class), buffer.readBoolean());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeEnum(toggle);
            buffer.writeBoolean(on);
        }
    }

    public static void registerPacket() {
        RepalamodMod.addNetworkMessage(Change.class, Change::write, Change::new, (message, context) -> {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player != null && (player.hasPermissions(2) || player.server.isSingleplayerOwner(player.getGameProfile()))) change(player.server, message.toggle, message.on);
            });
            context.get().setPacketHandled(true);
        });
        RepalamodMod.addNetworkMessage(Sync.class, Sync::write, Sync::new, (message, context) -> {
            if (context.get().getDirection().getReceptionSide().isClient()) context.get().enqueueWork(() -> setClient(Profile.fromJson(message.json)));
            context.get().setPacketHandled(true);
        });
    }

    private static Profile readServerFile() {
        Path file = FMLPaths.CONFIGDIR.get().resolve(SERVER_FILE);
        if (Files.exists(file)) return read(file);
        write(file, Profile.CLASSIC);
        return Profile.CLASSIC;
    }

    private static Profile read(Path file) {
        try {
            return Profile.fromJson(Files.readString(file));
        } catch (IOException | JsonParseException e) {
            RepalamodMod.LOGGER.error("Unreadable profile {}: the classic one is used", file, e);
            return Profile.CLASSIC;
        }
    }

    private static void write(Path file, Profile profile) {
        try {
            Files.writeString(file, profile.toJson());
        } catch (IOException e) {
            RepalamodMod.LOGGER.error("Could not save the profile {}", file, e);
        }
    }

    private record Sync(String json) {
        Sync(FriendlyByteBuf buffer) {
            this(buffer.readUtf());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeUtf(json);
        }
    }
}
