package net.mew.repalamod.content.quest;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.alignment.Alignments;
import net.mew.repalamod.content.economy.Bounties;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.faction.Faction;
import net.mew.repalamod.content.faction.Factions;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.job.Job;
import net.mew.repalamod.content.job.Jobs;
import net.mew.repalamod.profile.Profile;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToLongFunction;

/** The best players of the server, away or not: what a list needs is copied here when it changes. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Ranking extends SavedData {
    public enum Board {
        JOBS(Toggle.JOBS), MONEY(Toggle.ECONOMY), KILLS(null), BOUNTIES(Toggle.BOUNTIES), QUESTS(Toggle.QUESTS), FACTIONS(Toggle.FACTIONS), TRIXIUM(null);

        @Nullable
        private final Toggle toggle;

        Board(@Nullable Toggle toggle) {
            this.toggle = toggle;
        }

        public boolean in(Profile profile) {
            return this == TRIXIUM ? Hub.Page.TRIXIUM.in(profile) : toggle == null || profile.is(toggle);
        }
    }

    /** {@code head}: the player whose face stands next to the name. {@code under}: their faction, or nothing. */
    public record Line(String name, String head, String under, Component value) {}

    /** {@code own}: the place of the player, or of their faction, from 1; 0 without one. */
    public record View(int board, List<Line> lines, int own, Component ownValue) {
        public View(FriendlyByteBuf buffer) {
            this(buffer.readVarInt(), buffer.readList(b -> new Line(b.readUtf(), b.readUtf(), b.readUtf(), b.readComponent())), buffer.readVarInt(), buffer.readComponent());
        }

        public void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(board).writeCollection(lines, (b, line) -> b.writeUtf(line.name).writeUtf(line.head).writeUtf(line.under).writeComponent(line.value));
            buffer.writeVarInt(own).writeComponent(ownValue);
        }
    }

    public static final int LINES = 50;
    /** The same victim counts again after ten minutes. */
    private static final long SAME_VICTIM = 10 * 60 * 1000;
    private static final String FILE = "repalamod_ranking";

    private static final class Score {
        private String name = "?";
        private int levels, kills, deaths, quests;
    }

    private final Map<UUID, Score> scores = new HashMap<>();
    private static final Map<String, Long> LAST_KILLS = new HashMap<>();

    public static Ranking of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Ranking::load, Ranking::new, FILE);
    }

    private Score score(ServerPlayer player) {
        Score score = scores.computeIfAbsent(player.getUUID(), id -> new Score());
        score.name = player.getGameProfile().getName();
        setDirty();
        return score;
    }

    public void levels(ServerPlayer player) {
        int sum = 0;
        for (Job job : Job.values()) sum += Jobs.level(player, job);
        score(player).levels = sum;
    }

    void quests(ServerPlayer player) {
        score(player).quests++;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) of(player.server).levels(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer victim) || !(victim.getKillCredit() instanceof ServerPlayer killer) || killer == victim) return;
        if (Alignments.together(killer, victim)) return;
        long now = System.currentTimeMillis();
        LAST_KILLS.values().removeIf(time -> now - time > SAME_VICTIM);
        if (LAST_KILLS.put(killer.getUUID() + " " + victim.getUUID(), now) != null) return;
        Ranking ranking = of(killer.server);
        ranking.score(killer).kills++;
        ranking.score(victim).deaths++;
    }

    // --- The page ----------------------------------------------------------------------------------------------------

    public View view(ServerPlayer player, long wanted) {
        Board board = Board.values()[(int) Mth.clamp(wanted, 0, Board.values().length - 1)];
        Map<String, String> factions = factionsByPlayer(player.server);
        View view = switch (board) {
            case TRIXIUM -> trixium(player, board);
            case MONEY -> money(player, board);
            case BOUNTIES -> bounties(player, board);
            case FACTIONS -> factions(player, board);
            case JOBS -> players(player, board, score -> score.levels, score -> Component.translatable("ranking.repalamod.levels", score.levels));
            case QUESTS -> players(player, board, score -> score.quests, score -> Component.translatable("ranking.repalamod.days", score.quests));
            case KILLS -> players(player, board, score -> score.kills * 1000L - Math.min(999, score.deaths), score -> Component.translatable("ranking.repalamod.fights", score.kills, score.deaths));
        };
        if (board == Board.FACTIONS) return view;
        return new View(view.board, view.lines.stream().map(line -> new Line(line.name, line.head, factions.getOrDefault(line.name, ""), line.value)).toList(), view.own, view.ownValue);
    }

    private static Map<String, String> factionsByPlayer(MinecraftServer server) {
        Map<String, String> found = new HashMap<>();
        Factions factions = Factions.of(server);
        for (Faction faction : factions.all()) for (UUID member : faction.members().keySet()) found.put(factions.nameOf(member), faction.name());
        return found;
    }

    private static View trixium(ServerPlayer player, Board board) {
        Trixium trixium = Trixium.of(player.server);
        return new View(board.ordinal(), trixium.best().stream().map(line -> new Line(line.name(), line.head(), "", Component.literal(String.valueOf(line.amount())))).toList(), trixium.place(player.getUUID()), Component.literal(String.valueOf(trixium.amount(player.getUUID()))));
    }

    private View players(ServerPlayer player, Board board, ToLongFunction<Score> order, java.util.function.Function<Score, Component> text) {
        List<Score> sorted = scores.values().stream().filter(score -> order.applyAsLong(score) > 0).sorted(Comparator.comparingLong(order).reversed()).toList();
        Score own = scores.get(player.getUUID());
        int place = own == null ? 0 : sorted.indexOf(own) + 1;
        return new View(board.ordinal(), sorted.stream().limit(LINES).map(score -> new Line(score.name, score.name, "", text.apply(score))).toList(), place, place == 0 ? Component.empty() : text.apply(own));
    }

    private static View money(ServerPlayer player, Board board) {
        Economy economy = Economy.of(player.server);
        List<Map.Entry<String, Long>> all = economy.richest(Integer.MAX_VALUE);
        String name = player.getGameProfile().getName();
        int place = 0;
        for (int i = 0; i < all.size() && place == 0; i++) if (all.get(i).getKey().equals(name)) place = i + 1;
        return new View(board.ordinal(), all.stream().limit(LINES).map(entry -> new Line(entry.getKey(), entry.getKey(), "", Economy.text(entry.getValue()))).toList(), place, Economy.text(economy.money(player)));
    }

    private static View bounties(ServerPlayer player, Board board) {
        Bounties bounties = Bounties.of(player.server);
        long own = bounties.price(player);
        int place = own == 0 ? 0 : 1 + (int) bounties.all().stream().filter(head -> head.price() > own).count();
        return new View(board.ordinal(), bounties.all().stream().limit(LINES).map(head -> new Line(head.name(), head.name(), "", Economy.text(head.price()))).toList(), place, Economy.text(own));
    }

    private static View factions(ServerPlayer player, Board board) {
        Factions factions = Factions.of(player.server);
        List<Faction> all = factions.strongest();
        Faction own = factions.of(player);
        int place = own == null ? 0 : all.indexOf(own) + 1;
        return new View(board.ordinal(), all.stream().limit(LINES).map(faction -> new Line(faction.name(), factions.nameOf(faction.leader()), factions.nameOf(faction.leader()), power(factions, faction))).toList(), place, own == null ? Component.empty() : power(factions, own));
    }

    private static Component power(Factions factions, Faction faction) {
        return Component.translatable("ranking.repalamod.power", (int) factions.power(faction), faction.claims().size());
    }

    // --- Saved ---------------------------------------------------------------------------------------------------------

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        scores.forEach((id, score) -> {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("Player", id);
            saved.putString("Name", score.name);
            saved.putInt("Levels", score.levels);
            saved.putInt("Kills", score.kills);
            saved.putInt("Deaths", score.deaths);
            saved.putInt("Quests", score.quests);
            list.add(saved);
        });
        tag.put("Players", list);
        return tag;
    }

    public static Ranking load(CompoundTag tag) {
        Ranking ranking = new Ranking();
        for (Tag entry : tag.getList("Players", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) entry;
            Score score = new Score();
            score.name = saved.getString("Name");
            score.levels = saved.getInt("Levels");
            score.kills = saved.getInt("Kills");
            score.deaths = saved.getInt("Deaths");
            score.quests = saved.getInt("Quests");
            ranking.scores.put(saved.getUUID("Player"), score);
        }
        return ranking;
    }
}
