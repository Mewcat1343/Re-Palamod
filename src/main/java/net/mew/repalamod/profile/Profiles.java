package net.mew.repalamod.profile;

import com.google.gson.JsonParseException;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.bedrock.BedrockContent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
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
        if (toggle == Toggle.CORRUPTION) BedrockContent.onCorruption(minecraft);
        // the recipes are read again, and edited on the way
        if (toggle == Toggle.BEDROCK_CONTENT) minecraft.reloadResources(minecraft.getPackRepository().getSelectedIds());
    }

    /** "/setting corruption on": the only way to change a world that exists, for its owner and the operators. */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        var root = Commands.literal("setting").requires(source -> source.hasPermission(2) || source.getEntity() instanceof ServerPlayer player && player.server.isSingleplayerOwner(player.getGameProfile()));
        for (Toggle toggle : Toggle.values()) {
            if (!toggle.isLive()) continue;
            var name = Commands.literal(toggle.id()).executes(context -> tell(context.getSource(), toggle));
            for (boolean on : new boolean[] {true, false}) name.then(Commands.literal(on ? "on" : "off").executes(context -> {
                change(context.getSource().getServer(), toggle, on);
                return tell(context.getSource(), toggle);
            }));
            root.then(name);
        }
        event.getDispatcher().register(root);
    }

    private static int tell(CommandSourceStack source, Toggle toggle) {
        source.sendSuccess(() -> CommonComponents.optionStatus(Component.translatable("toggle.repalamod." + toggle.id()), server.is(toggle)), true);
        return server.is(toggle) ? 1 : 0;
    }

    public static void registerPacket() {
        RepalamodMod.addNetworkMessage(Sync.class, Sync::write, Sync::new, (message, context) -> {
            if (context.get().getDirection().getReceptionSide().isClient()) context.get().enqueueWork(() -> setClient(Profile.fromJson(message.json)));
            context.get().setPacketHandled(true);
        });
    }

    private static Profile readServerFile() {
        Path file = FMLPaths.CONFIGDIR.get().resolve(SERVER_FILE);
        if (Files.exists(file)) return read(file);
        Profile latest = Preset.LATEST.draft().build();
        write(file, latest);
        return latest;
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
