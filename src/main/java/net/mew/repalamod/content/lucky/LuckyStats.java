package net.mew.repalamod.content.lucky;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.bedrock.BedrockContent;
import net.mew.repalamod.content.milestone.Milestones;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/** The events each player has met, and the rewards for a quarter, a half, three quarters and all of those of a kind of block. */
public final class LuckyStats extends SavedData {
    public static final int TIERS = 4;

    /** What one player has of one pool. {@code claimed} has one bit for each reward taken. */
    private static final class Progress {
        final Set<String> seen = new LinkedHashSet<>();
        int claimed;
    }

    /** From the client. {@code claim} is the reward to take, or -1. */
    public record Ask(LuckyPool pool, int claim) {
        Ask(FriendlyByteBuf buffer) {
            this(buffer.readEnum(LuckyPool.class), buffer.readVarInt());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeEnum(pool).writeVarInt(claim);
        }
    }

    /** The events that were met, by their place in the pool. */
    public record View(LuckyPool pool, List<Integer> seen, int claimed) {
        View(FriendlyByteBuf buffer) {
            this(buffer.readEnum(LuckyPool.class), buffer.readList(FriendlyByteBuf::readVarInt), buffer.readVarInt());
        }

        /** Of those that can happen in this world. */
        public int count() {
            return (int) seen.stream().filter(i -> i < pool.events().size() && pool.events().get(i).happens(Profiles.current())).count();
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeEnum(pool);
            buffer.writeCollection(seen, FriendlyByteBuf::writeVarInt);
            buffer.writeVarInt(claimed);
        }
    }

    public static Consumer<View> onView = message -> {};
    private final Map<UUID, Map<LuckyPool, Progress>> players = new HashMap<>();

    static void registerPackets() {
        RepalamodMod.addNetworkMessage(Ask.class, Ask::write, Ask::new, (message, context) -> {
            ServerPlayer player = context.get().getSender();
            context.get().enqueueWork(() -> {
                if (player == null) return;
                LuckyStats stats = of(player.server);
                if (message.claim >= 0) stats.claim(player, message.pool, message.claim);
                RepalamodMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), stats.view(player, message.pool));
            });
            context.get().setPacketHandled(true);
        });
        RepalamodMod.addNetworkMessage(View.class, View::write, View::new, (message, context) -> {
            context.get().enqueueWork(() -> onView.accept(message));
            context.get().setPacketHandled(true);
        });
    }

    public static LuckyStats of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(LuckyStats::load, LuckyStats::new, RepalamodMod.MODID + "_lucky_stats");
    }

    /** From 0 to 3: enough events for a quarter, a half, three quarters, all. */
    public static boolean reached(LuckyPool pool, int seen, int tier) {
        return seen * TIERS >= pool.happening(Profiles.current()).size() * (tier + 1);
    }

    /** As on the wiki, without the trophies and the items that the mod does not have. */
    public static List<ItemStack> rewards(LuckyPool pool, int tier) {
        String[] rewards = switch (pool) {
            case PALADIUM -> new String[][] {{"paladium_lucky_block*10", "legendary_stone_random", "scroll"}, {"paladium_lucky_block*20", "endium_lucky_block"},
                    {"paladium_lucky_block*30", "bionic_snowball"}, {"lucky_sword", "jetpack"}}[tier];
            case FINDIUM -> new String[][] {{"findium_lucky_block*10", "radio"}, {"findium_lucky_block*20", "cave_helmet"}, {"findium_lucky_block*30", "megasafe"}, {"ultrasafe", "findium_block*4"}}[tier];
            default -> new String[] {pool.id() + "_lucky_block*5"};
        };
        return Arrays.stream(rewards).map(LuckyEffects::stack).map(BedrockContent::of).filter(stack -> !stack.isEmpty()).toList();
    }

    private Progress progress(UUID player, LuckyPool pool) {
        return players.computeIfAbsent(player, id -> new EnumMap<>(LuckyPool.class)).computeIfAbsent(pool, each -> new Progress());
    }

    public void discover(ServerPlayer player, LuckyEvent event) {
        if (!progress(player.getUUID(), event.pool()).seen.add(event.id())) return;
        setDirty();
        int seen = 0;
        for (LuckyPool pool : LuckyPool.values()) seen += view(player, pool).seen.size();
        if (seen >= 100) Milestones.reach(player, "lucky_events");
    }

    public boolean claim(ServerPlayer player, LuckyPool pool, int tier) {
        Progress progress = progress(player.getUUID(), pool);
        if (tier < 0 || tier >= TIERS || (progress.claimed >> tier & 1) != 0 || !reached(pool, view(player, pool).count(), tier)) return false;
        progress.claimed |= 1 << tier;
        setDirty();
        for (ItemStack stack : rewards(pool, tier)) if (!player.getInventory().add(stack)) player.drop(stack, false);
        return true;
    }

    public View view(ServerPlayer player, LuckyPool pool) {
        Progress progress = progress(player.getUUID(), pool);
        List<Integer> seen = new ArrayList<>();
        for (int i = 0; i < pool.events().size(); i++) if (progress.seen.contains(pool.events().get(i).id())) seen.add(i);
        return new View(pool, seen, progress.claimed);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        players.forEach((id, pools) -> {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("Player", id);
            pools.forEach((pool, progress) -> {
                if (progress.seen.isEmpty()) return;
                CompoundTag one = new CompoundTag();
                ListTag seen = new ListTag();
                progress.seen.forEach(event -> seen.add(StringTag.valueOf(event)));
                one.put("Seen", seen);
                one.putInt("Claimed", progress.claimed);
                saved.put(pool.id(), one);
            });
            list.add(saved);
        });
        tag.put("Players", list);
        return tag;
    }

    public static LuckyStats load(CompoundTag tag) {
        LuckyStats stats = new LuckyStats();
        for (Tag each : tag.getList("Players", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) each;
            for (LuckyPool pool : LuckyPool.values()) {
                if (!saved.contains(pool.id())) continue;
                Progress progress = stats.progress(saved.getUUID("Player"), pool);
                for (Tag event : saved.getCompound(pool.id()).getList("Seen", Tag.TAG_STRING)) progress.seen.add(event.getAsString());
                progress.claimed = saved.getCompound(pool.id()).getInt("Claimed");
            }
        }
        return stats;
    }
}
