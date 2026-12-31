package net.mew.repalamod.content.job;

import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.content.quest.Ranking;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.consumable.XpBoost;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Rate;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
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

import java.util.function.Consumer;
import java.util.stream.Stream;

/** Experience of each player in each job. Kept after death, told to the player only. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Jobs {
    private static final String DATA = "repalamod_jobs";
    /** Set by the client: a dedicated server never loads its screens. */
    public static Consumer<Sync> onSync = message -> {};

    /** All the totals, and what was just gained in which job (-1 for none). */
    public record Sync(int[] experience, int job, int gained) {
        Sync(FriendlyByteBuf buffer) {
            this(buffer.readVarIntArray(Job.values().length), buffer.readVarInt(), buffer.readVarInt());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeVarIntArray(experience).writeVarInt(job).writeVarInt(gained);
        }
    }

    private Jobs() {}

    public static void registerPacket() {
        RepalamodMod.addNetworkMessage(Sync.class, Sync::write, Sync::new, (message, context) -> {
            context.get().enqueueWork(() -> onSync.accept(message));
            context.get().setPacketHandled(true);
        });
    }

    private static CompoundTag data(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(DATA);
    }

    public static int experience(Player player, Job job) {
        return data(player).getInt(job.id());
    }

    public static int level(Player player, Job job) {
        return Job.levelOf(experience(player, job));
    }

    /** Nothing more to learn. */
    public static boolean finished(Player player, Job job) {
        return experience(player, job) >= Job.total(Job.MAX_LEVEL);
    }

    /** Bonus of a player in percent, 0 when the world has no jobs. */
    public static int bonus(Player player, Job job) {
        return Profiles.server().is(Toggle.JOBS) ? job.bonus(level(player, job)) : 0;
    }

    /** From work: multiplied by the potions, the stone of jobs and the profile. */
    public static void work(ServerPlayer player, Job job, double amount) {
        if (player.isCreative() || player.isSpectator()) return;
        give(player, job, (int) Math.round(amount * XpBoost.factor(player) * Profiles.server().get(Rate.JOB_XP)));
    }

    public static void give(ServerPlayer player, Job job, int amount) {
        if (amount <= 0 || !Profiles.server().is(Toggle.JOBS)) return;
        int before = experience(player, job), after = Math.min(Job.total(Job.MAX_LEVEL), before + amount);
        if (after == before) return;
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG), data = kept.getCompound(DATA);
        data.putInt(job.id(), after);
        kept.put(DATA, data);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        for (int level = Job.levelOf(before) + 1; level <= Job.levelOf(after); level++) reward(player, job, level);
        if (Job.levelOf(after) > Job.levelOf(before)) Ranking.of(player.server).levels(player);
        sync(player, job.ordinal(), after - before);
    }

    /** Up with the rewards, or down: what was won stays won. */
    public static void addLevels(ServerPlayer player, Job job, int levels) {
        int level = level(player, job), goal = Math.max(1, Math.min(Job.MAX_LEVEL, level + levels));
        if (goal > level) give(player, job, Job.total(goal) - experience(player, job));
        else if (goal < level) {
            CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG), data = kept.getCompound(DATA);
            int before = data.getInt(job.id());
            data.putInt(job.id(), Job.total(goal));
            kept.put(DATA, data);
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
            sync(player, job.ordinal(), Job.total(goal) - before);
        }
    }

    private static void reward(ServerPlayer player, Job job, int level) {
        player.sendSystemMessage(Component.translatable("message.repalamod.job.level", Component.translatable("job.repalamod." + job.id()).withStyle(style -> style.withColor(job.color & 0xFFFFFF)), level));
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 0.8F);
        player.giveExperiencePoints(20 * level);
        Economy.reward(player, 100L * level);
        if (level == 10) Milestones.reach(player, "job");
        if (level == Job.MAX_LEVEL) Milestones.reach(player, "job_master");
        if (Stream.of(Job.values()).allMatch(each -> level(player, each) == Job.MAX_LEVEL)) Milestones.reach(player, "job_all");
        ItemStack gift = level == Job.MAX_LEVEL ? new ItemStack(ModItems.LEGENDARY_STONE_RANDOM.get()) : level % 5 == 0 ? new ItemStack(ModItems.GIFT.get(), level / 5) : ItemStack.EMPTY;
        if (!gift.isEmpty() && !player.getInventory().add(gift)) player.drop(gift, false);
    }

    private static void sync(ServerPlayer player, int job, int gained) {
        if (player instanceof FakePlayer) return;
        int[] all = new int[Job.values().length];
        for (Job each : Job.values()) all[each.ordinal()] = experience(player, each);
        RepalamodMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), new Sync(all, job, gained));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player, -1, 0);
    }
}
