package net.mew.repalamod.content.event;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/** The event of a server: a question in the chat at random moments. The first right answer wins money. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Quiz {
    /** In ticks: the shortest and longest calm between two questions, and the time to answer. */
    private static final int CALM_MIN = 24_000, CALM_MAX = 48_000, TIME = 1200;
    public static final long PRIZE = 500;

    private record Question(String id, String... answers) {}

    private static final List<Question> QUESTIONS = List.of(new Question("portal", "10"), new Question("australia", "canberra"), new Question("planet", "jupiter"), new Question("titanic", "1912"), new Question("spider", "8", "huit", "eight", "acht", "ocho"),
            new Question("gold", "au"), new Question("hexagon", "6", "six", "sechs", "seis"), new Question("stack", "16"), new Question("bones", "206"), new Question("everest", "everest", "mont everest", "mount everest", "monte everest"));

    @Nullable
    private static Question asked;
    private static long calm = -1, left;

    private Quiz() {}

    private static boolean on(MinecraftServer server) {
        return Profiles.server().is(Toggle.WORLD_EVENTS) && (server.isDedicatedServer() || server.isPublished());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (asked != null) {
            if (--left <= 0) {
                say(server, Component.translatable("quiz.repalamod.over", asked.answers[0]).withStyle(ChatFormatting.GRAY));
                asked = null;
            }
            return;
        }
        double pace = Profiles.server().get(Rate.WORLD_EVENTS);
        if (pace <= 0 || !on(server) || server.getPlayerCount() == 0) return;
        RandomSource random = server.overworld().random;
        if (calm < 0) calm = Math.round(random.nextIntBetweenInclusive(CALM_MIN, CALM_MAX) / pace);
        else if (calm-- == 0) ask(server);
    }

    static void ask(MinecraftServer server) {
        asked = QUESTIONS.get(server.overworld().random.nextInt(QUESTIONS.size()));
        left = TIME;
        calm = -1;
        say(server, Component.translatable("quiz.repalamod.ask", Component.translatable("quiz.repalamod.question." + asked.id).withStyle(ChatFormatting.WHITE), Economy.text(PRIZE)).withStyle(ChatFormatting.GOLD));
    }

    /** Whether these words answer the question of the moment. The first who finds is paid. */
    static boolean answer(ServerPlayer player, String words) {
        if (asked == null || !List.of(asked.answers).contains(plain(words))) return false;
        asked = null;
        say(player.server, Component.translatable("quiz.repalamod.won", player.getDisplayName(), words.strip(), Economy.text(PRIZE)).withStyle(ChatFormatting.GREEN));
        Economy.reward(player, PRIZE);
        return true;
    }

    /** For the tests. */
    static String solution() {
        return asked == null ? "" : asked.answers[0];
    }

    private static String plain(String words) {
        return Normalizer.normalize(words, Normalizer.Form.NFD).replaceAll("\\p{M}", "").replaceAll("[.!?]+$", "").strip().toLowerCase(Locale.ROOT);
    }

    private static void say(MinecraftServer server, Component text) {
        server.getPlayerList().broadcastSystemMessage(text, false);
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        String words = event.getRawText();
        // after the message itself, so that everybody reads the answer first
        player.server.tell(new net.minecraft.server.TickTask(player.server.getTickCount() + 1, () -> answer(player, words)));
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("event").requires(source -> source.hasPermission(2)).then(Commands.literal("start").executes(context -> {
            ask(context.getSource().getServer());
            return 1;
        })));
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        asked = null;
        calm = -1;
    }
}
