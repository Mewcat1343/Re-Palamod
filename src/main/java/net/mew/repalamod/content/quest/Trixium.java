package net.mew.repalamod.content.quest;

import net.mew.repalamod.content.faction.Faction;
import net.mew.repalamod.content.faction.Factions;
import net.mew.repalamod.content.hub.Hub.Ask;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The race of trixium: what the players give is gone for good and counts for them and for their faction. Each amount
 * reached gives a reward, better and better. The amounts follow the page of Paladium, the rewards are choices of this mod.
 */
public final class Trixium extends SavedData {
    public record Reward(int amount, List<Supplier<ItemStack>> gifts) {
        public List<ItemStack> stacks() {
            return gifts.stream().map(Supplier::get).toList();
        }
    }

    public static final int PER_BLOCK = 9;
    private static final int LINES = 50;
    private static final String FILE = "repalamod_trixium";

    public static final List<Reward> REWARDS = List.of(
            reward(100, of(ModItems.PALADIUM_INGOT, 8)),
            reward(250, of(ModItems.PALADIUM_INGOT, 16)),
            reward(500, () -> new ItemStack(ModBlocks.PALADIUM_LUCKY_BLOCK.get(), 2)),
            reward(1000, of(ModItems.FINDIUM, 16), of(ModItems.GREEN_PALADIUM_INGOT, 2)),
            reward(1500, of(ModItems.GREEN_PALADIUM_INGOT, 6)),
            reward(2000, () -> new ItemStack(ModBlocks.PALADIUM_LUCKY_BLOCK.get(), 8)),
            reward(3000, of(ModItems.ENDIUM_NUGGET, 2)),
            reward(4000, of(ModItems.LEGENDARY_STONE_RANDOM, 1)),
            reward(5000, of(ModItems.ENDIUM_NUGGET, 5), of(ModItems.GREEN_PALADIUM_INGOT, 8)),
            reward(7500, () -> new ItemStack(ModBlocks.ENDIUM_LUCKY_BLOCK.get())),
            reward(10_000, of(ModItems.ENDIUM_INGOT, 1)),
            reward(15_000, of(ModItems.ENDIUM_HEART, 1)),
            reward(20_000, of(ModItems.ENDIUM_INGOT, 2), of(ModItems.LEGENDARY_STONE_RANDOM, 1)),
            reward(30_000, () -> new ItemStack(ModBlocks.ENDIUM_LUCKY_BLOCK.get(), 4)),
            reward(50_000, of(ModItems.ENDIUM_INGOT, 6), of(ModItems.ENDIUM_HEART, 1)));

    private static Supplier<ItemStack> of(Supplier<Item> item, int count) {
        return () -> new ItemStack(item.get(), count);
    }

    @SafeVarargs
    private static Reward reward(int amount, Supplier<ItemStack>... gifts) {
        return new Reward(amount, List.of(gifts));
    }

    /** {@code head}: the player whose face stands next to the name. */
    public record Line(String name, String head, long amount) {
        Line(FriendlyByteBuf buffer) {
            this(buffer.readUtf(), buffer.readUtf(), buffer.readVarLong());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeUtf(name).writeUtf(head).writeVarLong(amount);
        }
    }

    /** {@code claimed}: one bit for each reward already taken. Places count from 1; 0 without one. */
    public record View(long own, int claimed, int place, List<Line> players, String faction, long factionOwn, int factionPlace, List<Line> factions, Component message) {
        public View(FriendlyByteBuf buffer) {
            this(buffer.readVarLong(), buffer.readVarInt(), buffer.readVarInt(), buffer.readList(Line::new), buffer.readUtf(), buffer.readVarLong(), buffer.readVarInt(), buffer.readList(Line::new), buffer.readComponent());
        }

        public void write(FriendlyByteBuf buffer) {
            buffer.writeVarLong(own).writeVarInt(claimed).writeVarInt(place).writeCollection(players, (b, line) -> line.write(b));
            buffer.writeUtf(faction).writeVarLong(factionOwn).writeVarInt(factionPlace).writeCollection(factions, (b, line) -> line.write(b));
            buffer.writeComponent(message);
        }
    }

    private static final class Score {
        private String name = "?";
        private long amount;
        private int claimed;
    }

    private final Map<UUID, Score> scores = new HashMap<>();

    public static Trixium of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Trixium::load, Trixium::new, FILE);
    }

    private Score score(ServerPlayer player) {
        Score score = scores.computeIfAbsent(player.getUUID(), id -> new Score());
        score.name = player.getGameProfile().getName();
        return score;
    }

    // --- The page ----------------------------------------------------------------------------------------------------

    /** To give: the first number is 1 for blocks, the second the most to take from the bag. To take: the reward. */
    public View answer(ServerPlayer player, Ask ask) {
        Component message = switch (ask.action()) {
            case SELL -> deposit(player, ask.first() == 1, (int) Mth.clamp(ask.second(), 0, 64 * 36));
            case TAKE -> claim(player, ask.first());
            default -> CommonComponents.EMPTY;
        };
        List<Score> sorted = sorted();
        Score own = score(player);
        List<Line> factions = factions(player.server);
        Faction faction = Factions.of(player.server).of(player);
        int factionPlace = 0;
        long factionOwn = 0;
        for (int i = 0; faction != null && i < factions.size(); i++) if (factions.get(i).name.equals(faction.name())) {
            factionPlace = i + 1;
            factionOwn = factions.get(i).amount;
        }
        return new View(own.amount, own.claimed, sorted.indexOf(own) + 1, lines(sorted), faction == null ? "" : faction.name(), factionOwn, factionPlace, factions.stream().limit(LINES).toList(), message);
    }

    private Component deposit(ServerPlayer player, boolean blocks, int most) {
        Item item = blocks ? ModBlocks.TRIXIUM_BLOCK.get().asItem() : ModItems.TRIXIUM.get();
        int given = most <= 0 ? 0 : player.getInventory().clearOrCountMatchingItems(stack -> stack.is(item), most, player.inventoryMenu.getCraftSlots());
        if (given == 0) return Component.translatable("trixium.repalamod.nothing").withStyle(ChatFormatting.RED);
        player.containerMenu.broadcastChanges();
        long amount = (long) given * (blocks ? PER_BLOCK : 1);
        score(player).amount += amount;
        setDirty();
        return Component.translatable("trixium.repalamod.given", amount).withStyle(ChatFormatting.GREEN);
    }

    private Component claim(ServerPlayer player, long which) {
        if (which < 0 || which >= REWARDS.size()) return CommonComponents.EMPTY;
        Reward reward = REWARDS.get((int) which);
        Score score = score(player);
        int bit = 1 << (int) which;
        if ((score.claimed & bit) != 0 || score.amount < reward.amount) return CommonComponents.EMPTY;
        score.claimed |= bit;
        setDirty();
        for (ItemStack gift : reward.stacks()) if (!player.getInventory().add(gift)) player.drop(gift, false);
        return Component.translatable("trixium.repalamod.taken", reward.amount).withStyle(ChatFormatting.GREEN);
    }

    private List<Score> sorted() {
        return scores.values().stream().filter(score -> score.amount > 0).sorted(Comparator.comparingLong((Score score) -> score.amount).reversed()).toList();
    }

    private static List<Line> lines(List<Score> sorted) {
        return sorted.stream().limit(LINES).map(score -> new Line(score.name, score.name, score.amount)).toList();
    }

    /** What the members of today have given. */
    private List<Line> factions(MinecraftServer server) {
        Factions factions = Factions.of(server);
        return factions.all().stream().map(faction -> new Line(faction.name(), factions.nameOf(faction.leader()), faction.members().keySet().stream().map(scores::get).filter(java.util.Objects::nonNull).mapToLong(score -> score.amount).sum()))
                .filter(line -> line.amount > 0).sorted(Comparator.comparingLong(Line::amount).reversed()).toList();
    }

    List<Line> best() {
        return lines(sorted());
    }

    int place(UUID player) {
        Score score = scores.get(player);
        return score == null ? 0 : sorted().indexOf(score) + 1;
    }

    long amount(@Nullable UUID player) {
        Score score = scores.get(player);
        return score == null ? 0 : score.amount;
    }

    // --- Saved ---------------------------------------------------------------------------------------------------------

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        scores.forEach((id, score) -> {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("Player", id);
            saved.putString("Name", score.name);
            saved.putLong("Amount", score.amount);
            saved.putInt("Claimed", score.claimed);
            list.add(saved);
        });
        tag.put("Players", list);
        return tag;
    }

    public static Trixium load(CompoundTag tag) {
        Trixium trixium = new Trixium();
        for (Tag entry : tag.getList("Players", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) entry;
            Score score = new Score();
            score.name = saved.getString("Name");
            score.amount = saved.getLong("Amount");
            score.claimed = saved.getInt("Claimed");
            trixium.scores.put(saved.getUUID("Player"), score);
        }
        return trixium;
    }
}
