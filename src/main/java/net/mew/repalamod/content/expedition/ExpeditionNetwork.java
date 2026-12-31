package net.mew.repalamod.content.expedition;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.boss.BossKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Everything the server tells of the expeditions, and the clicks it hears back. */
public final class ExpeditionNetwork {
    /** Set by the client: a dedicated server never loads its screens. */
    public static Consumer<Lobby> onLobby = message -> {};
    public static Consumer<State> onState = message -> {};
    public static Consumer<Offer> onOffer = message -> {};
    public static Consumer<Result> onResult = message -> {};

    private ExpeditionNetwork() {}

    /**
     * The team in front of a gate; an empty one closes the screen. {@code ready} has one number for each member: 1 for the protection, 2 for the bag.
     * {@code ranks} has the best rank of each size of each dungeon, -1 for none. {@code choice} tells what the leader may change: 1 the dungeon, 2 the size.
     */
    public record Lobby(BlockPos gate, List<String> members, int[] ready, int self, int dungeon, int difficulty, int choice, boolean closed, int unlocked, int[] ranks) {
        static Lobby none(BlockPos gate) {
            return new Lobby(gate, List.of(), new int[0], 0, 0, 1, 0, false, 0, new int[0]);
        }

        Lobby(FriendlyByteBuf b) {
            this(b.readBlockPos(), b.readList(FriendlyByteBuf::readUtf), b.readVarIntArray(8), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readVarIntArray(32));
        }

        void write(FriendlyByteBuf b) {
            b.writeBlockPos(gate);
            b.writeCollection(members, FriendlyByteBuf::writeUtf);
            b.writeVarIntArray(ready).writeVarInt(self).writeVarInt(dungeon).writeVarInt(difficulty).writeVarInt(choice).writeBoolean(closed);
            b.writeVarInt(unlocked).writeVarIntArray(ranks);
        }

        public BossKind kind() {
            return BossKind.GUARDIANS.get(Math.floorMod(dungeon, BossKind.GUARDIANS.size()));
        }

        /** Of the dungeon shown, -1 when that size was never won. */
        public int rank(int size) {
            int place = dungeon * ExpeditionRun.DIFFICULTIES + size - 1;
            return place < ranks.length ? ranks[place] : -1;
        }
    }

    public enum Click { DUNGEON, DIFFICULTY, CLOSED, KICK, START, LEAVE }

    /** A click in the screen of the gate. */
    public record LobbyClick(BlockPos gate, Click click, int value) {
        LobbyClick(FriendlyByteBuf b) {
            this(b.readBlockPos(), b.readEnum(Click.class), b.readVarInt());
        }

        void write(FriendlyByteBuf b) {
            b.writeBlockPos(gate).writeEnum(click).writeVarInt(value);
        }
    }

    /** For the top of the screen. No rooms: the expedition is over. */
    public record State(int[] rooms, int total, int lives, int shards, int seconds, int score, boolean clock, String goal, int count, int dungeon, int size) {
        public static final State NONE = new State(new int[0], 0, 0, 0, 0, 0, false, "", 0, 0, 1);

        State(FriendlyByteBuf b) {
            this(b.readVarIntArray(16), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readUtf(32), b.readVarInt(), b.readVarInt(), b.readVarInt());
        }

        void write(FriendlyByteBuf b) {
            b.writeVarIntArray(rooms).writeVarInt(total).writeVarInt(lives).writeVarInt(shards).writeVarInt(seconds).writeVarInt(score).writeBoolean(clock);
            b.writeUtf(goal, 32).writeVarInt(count).writeVarInt(dungeon).writeVarInt(size);
        }
    }

    public enum OfferKind { ROOMS, BOOSTS, SHOP }

    /** Cards to choose from. {@code cards} are ordinals: rooms, powers or goods; {@code prices} is empty when they are free. */
    public record Offer(OfferKind kind, int[] cards, int[] prices, int shards) {
        Offer(FriendlyByteBuf b) {
            this(b.readEnum(OfferKind.class), b.readVarIntArray(8), b.readVarIntArray(8), b.readVarInt());
        }

        void write(FriendlyByteBuf b) {
            b.writeEnum(kind).writeVarIntArray(cards).writeVarIntArray(prices).writeVarInt(shards);
        }
    }

    public record Pick(OfferKind kind, int index) {
        Pick(FriendlyByteBuf b) {
            this(b.readEnum(OfferKind.class), b.readVarInt());
        }

        void write(FriendlyByteBuf b) {
            b.writeEnum(kind).writeVarInt(index);
        }
    }

    public record Card(Rarity rarity, ItemStack stack) {}

    /** The end, or a {@code chest} opened after a room. */
    public record Result(boolean chest, boolean won, int rank, int seconds, int score, List<Card> cards) {
        Result(FriendlyByteBuf b) {
            this(b.readBoolean(), b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readList(c -> new Card(c.readEnum(Rarity.class), c.readItem())));
        }

        void write(FriendlyByteBuf b) {
            b.writeBoolean(chest).writeBoolean(won);
            b.writeVarInt(rank).writeVarInt(seconds).writeVarInt(score);
            b.writeCollection(cards, (c, card) -> c.writeEnum(card.rarity).writeItem(card.stack));
        }
    }

    public static void registerPackets() {
        RepalamodMod.addNetworkMessage(Lobby.class, Lobby::write, Lobby::new, toClient(message -> onLobby.accept(message)));
        RepalamodMod.addNetworkMessage(State.class, State::write, State::new, toClient(message -> onState.accept(message)));
        RepalamodMod.addNetworkMessage(Offer.class, Offer::write, Offer::new, toClient(message -> onOffer.accept(message)));
        RepalamodMod.addNetworkMessage(Result.class, Result::write, Result::new, toClient(message -> onResult.accept(message)));
        RepalamodMod.addNetworkMessage(LobbyClick.class, LobbyClick::write, LobbyClick::new, toServer(ExpeditionLobbies::click));
        RepalamodMod.addNetworkMessage(Pick.class, Pick::write, Pick::new, toServer((player, pick) -> {
            ExpeditionRun run = Expeditions.of(player);
            if (run != null) run.pick(player, pick.kind, pick.index);
        }));
    }

    private static <T> BiConsumer<T, Supplier<NetworkEvent.Context>> toClient(Consumer<T> handler) {
        return (message, context) -> {
            if (context.get().getDirection().getReceptionSide().isClient()) context.get().enqueueWork(() -> handler.accept(message));
            context.get().setPacketHandled(true);
        };
    }

    private static <T> BiConsumer<T, Supplier<NetworkEvent.Context>> toServer(BiConsumer<ServerPlayer, T> handler) {
        return (message, context) -> {
            ServerPlayer player = context.get().getSender();
            if (player != null) context.get().enqueueWork(() -> handler.accept(player, message));
            context.get().setPacketHandled(true);
        };
    }

    static void send(ServerPlayer player, Object message) {
        if (!(player instanceof FakePlayer)) RepalamodMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
