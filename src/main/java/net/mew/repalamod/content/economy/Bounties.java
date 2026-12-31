package net.mew.repalamod.content.economy;

import com.mojang.brigadier.arguments.LongArgumentType;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.economy.Economy.Answer;
import net.mew.repalamod.content.faction.Factions;
import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Money promised for the head of a player. It leaves the purse at once, adds up, and goes to whoever wins the fight. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Bounties extends SavedData {
    public static final long LEAST = 100;
    private static final String FILE = "repalamod_bounties";

    public record Head(String name, long price) {}

    private final Map<UUID, Head> heads = new HashMap<>();

    public static Bounties of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Bounties::load, Bounties::new, FILE);
    }

    public static boolean on() {
        return Economy.on() && Profiles.server().is(Toggle.BOUNTIES);
    }

    public long price(Player player) {
        Head head = heads.get(player.getUUID());
        return head == null ? 0 : head.price;
    }

    /** The dearest first. */
    public List<Head> all() {
        return heads.values().stream().sorted(Comparator.comparingLong(Head::price).reversed()).toList();
    }

    public Answer place(ServerPlayer from, ServerPlayer target, long amount) {
        if (from == target) return no("self");
        if (amount < LEAST) return no("too_small", Economy.text(LEAST));
        if (Factions.of(from.server).friendly(from, target)) return no("friend");
        long price = price(target) + amount;
        if (price > Economy.MAX_PRICE) return no("too_much");
        if (!Economy.of(from.server).change(from, -amount)) return Economy.no("too_poor");
        heads.put(target.getUUID(), new Head(target.getGameProfile().getName(), price));
        setDirty();
        from.server.getPlayerList().broadcastSystemMessage(line("placed", from.getDisplayName(), Economy.text(amount), target.getDisplayName(), Economy.text(price)), false);
        return new Answer(true, Component.empty());
    }

    private void collect(ServerPlayer killer, ServerPlayer victim) {
        Head head = heads.remove(victim.getUUID());
        if (head == null) return;
        setDirty();
        Economy.of(killer.server).change(killer, head.price);
        killer.server.getPlayerList().broadcastSystemMessage(line("collected", killer.getDisplayName(), Economy.text(head.price), victim.getDisplayName()), false);
        Milestones.reach(killer, "bounty");
    }

    /** Also when the victim falls or leaves the game to escape: the last attacker counts. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer victim) || !(victim.getKillCredit() instanceof ServerPlayer killer) || killer == victim) return;
        if (on() && !Factions.of(killer.server).friendly(killer, victim)) of(killer.server).collect(killer, victim);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !on()) return;
        long price = of(player.server).price(player);
        if (price > 0) player.sendSystemMessage(line("yours", Economy.text(price)));
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("bounty").requires(source -> on())
                .executes(context -> {
                    List<Head> all = of(context.getSource().getServer()).all();
                    if (all.isEmpty()) context.getSource().sendSystemMessage(line("none"));
                    int place = 0;
                    for (Head head : all.subList(0, Math.min(10, all.size()))) {
                        context.getSource().sendSystemMessage(Component.literal(++place + ". " + head.name + " ").withStyle(ChatFormatting.GOLD).append(Economy.text(head.price).withStyle(ChatFormatting.GREEN)));
                    }
                    return all.size();
                })
                .then(Commands.argument("player", EntityArgument.player()).then(Commands.argument("amount", LongArgumentType.longArg(1, Economy.MAX_PRICE)).executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    Answer answer = of(player.server).place(player, EntityArgument.getPlayer(context, "player"), LongArgumentType.getLong(context, "amount"));
                    // everybody reads the good news, the player included
                    if (!answer.ok()) player.sendSystemMessage(answer.message());
                    return answer.ok() ? 1 : 0;
                }))));
    }

    private static Component line(String key, Object... values) {
        return Component.translatable("bounty.repalamod." + key, values).withStyle(ChatFormatting.GOLD);
    }

    private static Answer no(String key, Object... values) {
        return new Answer(false, Component.translatable("bounty.repalamod." + key, values).withStyle(ChatFormatting.RED));
    }

    // --- Saved ---------------------------------------------------------------------------------------------------------

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        heads.forEach((id, head) -> {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("Player", id);
            saved.putString("Name", head.name);
            saved.putLong("Price", head.price);
            list.add(saved);
        });
        tag.put("Heads", list);
        return tag;
    }

    public static Bounties load(CompoundTag tag) {
        Bounties bounties = new Bounties();
        for (Tag entry : tag.getList("Heads", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) entry;
            if (saved.getLong("Price") > 0) bounties.heads.put(saved.getUUID("Player"), new Head(saved.getString("Name"), saved.getLong("Price")));
        }
        return bounties;
    }
}
