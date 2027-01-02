package net.mew.repalamod.content.job;

import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.content.quest.Ranking;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.alignment.Alignments;
import net.mew.repalamod.content.consumable.XpBoost;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** Experience of each player in each job. Kept after death, told to the player only. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Jobs {
    private static final String DATA = "repalamod_jobs", CURVE = "curve";
    private static final int VERSION = 3;
    /** The experience of the player of this client, from the last message. */
    private static int[] known = new int[Job.values().length];
    /** Set by the client: a dedicated server never loads its screens. */
    public static Consumer<Sync> onSync = message -> {};

    /** All the totals, what was just gained in which job (-1 for none), and the tokens not spent yet. */
    public record Sync(int[] experience, int job, int gained, List<JobTokens.Token> tokens) {
        Sync(FriendlyByteBuf buffer) {
            this(buffer.readVarIntArray(Job.values().length), buffer.readVarInt(), buffer.readVarInt(), buffer.readList(JobTokens.Token::new));
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeVarIntArray(experience).writeVarInt(job).writeVarInt(gained);
            buffer.writeCollection(tokens, (b, token) -> token.write(b));
        }
    }

    private Jobs() {}

    public static void registerPacket() {
        RepalamodMod.addNetworkMessage(Sync.class, Sync::write, Sync::new, (message, context) -> {
            context.get().enqueueWork(() -> {
                known = message.experience;
                onSync.accept(message);
            });
            context.get().setPacketHandled(true);
        });
    }

    private static CompoundTag data(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(DATA);
    }

    public static int experience(Player player, Job job) {
        return player.level().isClientSide ? known[job.ordinal()] : data(player).getInt(job.id());
    }

    public static int level(Player player, Job job) {
        return Job.levelOf(experience(player, job));
    }

    /** Nothing more to learn. */
    public static boolean finished(Player player, Job job) {
        return experience(player, job) >= Job.total(Job.maxLevel());
    }

    /** Bonus of a player in percent, 0 when the world has no jobs. */
    public static int bonus(Player player, Job job) {
        return Profiles.server().is(Toggle.JOBS) ? job.bonus(level(player, job)) : 0;
    }

    /** From work: multiplied by the potions, the stone of jobs and the profile. */
    public static void work(ServerPlayer player, Job job, double amount) {
        if (player.isCreative() || player.isSpectator()) return;
        give(player, job, (int) Math.round(amount * XpBoost.factor(player) * Alignments.factor(player) * Profiles.server().get(Rate.JOB_XP)));
    }

    public static void give(ServerPlayer player, Job job, int amount) {
        if (amount <= 0 || !Profiles.server().is(Toggle.JOBS)) return;
        int before = experience(player, job), after = (int) Math.min(Job.total(Job.maxLevel()), (long) before + amount);
        if (after == before) return;
        write(player, job, after);
        if (before == 0) reward(player, job, 1);
        for (int level = Job.levelOf(before) + 1; level <= Job.levelOf(after); level++) reward(player, job, level);
        if (Job.levelOf(after) > Job.levelOf(before)) Ranking.of(player.server).levels(player);
        sync(player, job.ordinal(), after - before);
    }

    /** Up with the rewards, or down: what was won stays won. */
    public static void addLevels(ServerPlayer player, Job job, int levels) {
        int level = level(player, job), goal = Math.max(1, Math.min(Job.maxLevel(), level + levels));
        if (goal > level) give(player, job, Job.total(goal) - experience(player, job));
        else if (goal < level) {
            int before = experience(player, job);
            // one point at least: the gifts of the first level come only once
            write(player, job, Math.max(1, Job.total(goal)));
            sync(player, job.ordinal(), Job.total(goal) - before);
        }
    }

    private static void write(Player player, Job job, int experience) {
        change(player, data -> {
            data.putInt(job.id(), experience);
            data.putInt(CURVE, VERSION);
        });
    }

    public static List<JobTokens.Token> tokens(Player player) {
        return JobTokens.read(data(player));
    }

    static void change(Player player, Consumer<CompoundTag> change) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG), data = kept.getCompound(DATA);
        change.accept(data);
        kept.put(DATA, data);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
    }

    /** The curves of the former versions asked for less: a player who comes back keeps the levels won with them. */
    private static void convert(ServerPlayer player) {
        CompoundTag data = data(player);
        if (data.isEmpty() || data.getInt(CURVE) == VERSION) return;
        if (data.getInt(CURVE) == 2) {
            for (Job job : Job.values()) if (data.getInt(job.id()) > 0) write(player, job, Math.max(1, (int) Math.ceil(data.getInt(job.id()) * Job.BASE / Job.FORMER_BASE)));
            return;
        }
        for (Job job : Job.values()) {
            int old = data.getInt(job.id()), level = 1, total = 0;
            while (level < Job.STEPS && old >= total + firstCurve(level)) total += firstCurve(level++);
            if (old > 0) write(player, job, Math.max(1, Job.total(Job.levelOfStep(level))));
        }
    }

    private static int firstCurve(int level) {
        return (int) Math.round(60 * Math.pow(level, 1.5) / 10) * 10;
    }

    private static void reward(ServerPlayer player, Job job, int level) {
        player.sendSystemMessage(Component.translatable("message.repalamod.job.level", Component.translatable("job.repalamod." + job.id()).withStyle(style -> style.withColor(job.color & 0xFFFFFF)), level));
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 0.8F);
        player.giveExperiencePoints(20 * Job.step(level));
        Economy.reward(player, JobTable.money(level));
        if (Job.step(level) >= 10) Milestones.reach(player, "job");
        if (Job.step(level) == Job.STEPS) Milestones.reach(player, "job_master");
        if (Stream.of(Job.values()).allMatch(each -> Job.step(level(player, each)) == Job.STEPS)) Milestones.reach(player, "job_all");
        JobTokens.levelUp(player, job, level);
        for (ItemStack gift : JobTable.gifts(job, level)) if (!player.getInventory().add(gift)) player.drop(gift, false);
    }

    static void sync(ServerPlayer player) {
        sync(player, -1, 0);
    }

    private static void sync(ServerPlayer player, int job, int gained) {
        if (player instanceof FakePlayer) return;
        int[] all = new int[Job.values().length];
        for (Job each : Job.values()) all[each.ordinal()] = experience(player, each);
        RepalamodMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), new Sync(all, job, gained, tokens(player)));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        convert(player);
        sync(player, -1, 0);
    }
}
