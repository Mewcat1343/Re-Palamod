package net.mew.repalamod.content.expedition;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.dungeon.JarBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The expeditions under way, the rules of their dimension and what each player keeps of them. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Expeditions {
    private static final String DATA = "repalamod_expedition", HOME = "Home", GIFTS = "Gifts", BEST = "Ranks";
    private static final List<ExpeditionRun> RUNS = new ArrayList<>();
    /** The thorns of a player must not answer to thorns. */
    private static boolean stinging;

    private Expeditions() {}

    @Nullable
    public static ExpeditionRun of(Entity player) {
        for (ExpeditionRun run : RUNS) if (run.has(player.getUUID())) return run;
        return null;
    }

    /** Builds the first room and sends the team there. */
    public static ExpeditionRun start(List<ServerPlayer> team, BossKind dungeon, int difficulty) {
        ServerLevel level = ExpeditionWorld.of(team.get(0).server);
        int slot = 0;
        while (taken(slot)) slot++;
        ExpeditionRun run = new ExpeditionRun(level, slot, dungeon, difficulty, team, RandomSource.create().nextLong());
        RUNS.add(run);
        for (ServerPlayer player : team) {
            player.closeContainer();
            CompoundTag data = data(player), home = new CompoundTag();
            // from one expedition straight to another, the way home stays the same
            if (!ExpeditionWorld.is(player.level())) {
                home.putString("Dimension", player.level().dimension().location().toString());
                home.putDouble("X", player.getX());
                home.putDouble("Y", player.getY());
                home.putDouble("Z", player.getZ());
                home.putFloat("Turn", player.getYRot());
                data.put(HOME, home);
                save(player, data);
            }
            var place = run.room().entrance();
            player.teleportTo(level, place.x, place.y, place.z, -90.0F, 0.0F);
        }
        return run;
    }

    private static boolean taken(int slot) {
        return RUNS.stream().anyMatch(run -> run.slot == slot);
    }

    // --- What a player keeps -----------------------------------------------------------------------------------------

    private static CompoundTag data(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(DATA);
    }

    private static void save(Player player, CompoundTag data) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        kept.put(DATA, data);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
    }

    /** Best rank for each size of each dungeon, -1 when it was never won. */
    static int[] best(Player player) {
        int[] saved = data(player).getIntArray(BEST), best = new int[BossKind.GUARDIANS.size() * ExpeditionRun.DIFFICULTIES];
        for (int i = 0; i < best.length; i++) best[i] = i < saved.length ? saved[i] - 1 : -1;
        return best;
    }

    private static int place(BossKind dungeon, int size) {
        return BossKind.GUARDIANS.indexOf(dungeon) * ExpeditionRun.DIFFICULTIES + size - 1;
    }

    static int best(Player player, BossKind dungeon, int size) {
        return best(player)[place(dungeon, size)];
    }

    /** A size opens once the one before is won, in each dungeon. */
    static int unlocked(Player player, BossKind dungeon) {
        int unlocked = 1;
        while (unlocked < ExpeditionRun.DIFFICULTIES && best(player, dungeon, unlocked) >= 0) unlocked++;
        return unlocked;
    }

    static void record(ServerPlayer player, BossKind dungeon, int difficulty, Rank rank) {
        int[] best = best(player);
        int place = place(dungeon, difficulty);
        best[place] = Math.max(best[place], rank.ordinal());
        for (int i = 0; i < best.length; i++) best[i]++;
        CompoundTag data = data(player);
        data.putIntArray(BEST, best);
        save(player, data);
    }

    /** The prizes wait for the way home: nothing falls in the empty dimension. */
    static void keep(ServerPlayer player, ItemStack prize) {
        CompoundTag data = data(player);
        ListTag gifts = data.getList(GIFTS, Tag.TAG_COMPOUND);
        gifts.add(prize.save(new CompoundTag()));
        data.put(GIFTS, gifts);
        save(player, data);
    }

    /** How many prizes wait for the way home. */
    static int kept(Player player) {
        return data(player).getList(GIFTS, Tag.TAG_COMPOUND).size();
    }

    static void sendHome(ServerPlayer player) {
        CompoundTag home = data(player).getCompound(HOME);
        ServerLevel level = home.contains("Dimension") ? player.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(home.getString("Dimension")))) : null;
        if (level != null && !ExpeditionWorld.is(level)) {
            player.teleportTo(level, home.getDouble("X"), home.getDouble("Y"), home.getDouble("Z"), home.getFloat("Turn"), 0.0F);
        } else {
            ServerLevel overworld = player.server.overworld();
            var spawn = overworld.getSharedSpawnPos();
            player.teleportTo(overworld, spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D, 0.0F, 0.0F);
        }
        left(player);
    }

    /** Out of the dimension, by the end of the expedition or by any other way. */
    private static void left(ServerPlayer player) {
        ExpeditionRun run = of(player);
        if (run != null) run.forget(player);
        CompoundTag data = data(player);
        if (!data.contains(HOME) && !data.contains(GIFTS)) return;
        for (Tag gift : data.getList(GIFTS, Tag.TAG_COMPOUND)) {
            ItemStack stack = ItemStack.of((CompoundTag) gift);
            if (!stack.isEmpty()) DungeonGear.give(player, stack);
        }
        data.remove(HOME);
        data.remove(GIFTS);
        save(player, data);
        player.resetFallDistance();
    }

    // --- The course of things ----------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ExpeditionLobbies.tick(event.getServer());
        for (ExpeditionRun run : List.copyOf(RUNS)) run.tick();
        RUNS.removeIf(ExpeditionRun::isOver);
        ServerLevel level = ExpeditionWorld.of(event.getServer());
        if (level == null || event.getServer().getTickCount() % 20 != 0) return;
        for (ServerPlayer player : List.copyOf(level.players())) if (!free(player) && of(player) == null) sendHome(player);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        RUNS.clear();
        ExpeditionLobbies.clear();
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ExpeditionRun run = event.getEntity() instanceof ServerPlayer ? of(event.getEntity()) : null;
        if (run != null) run.forget((ServerPlayer) event.getEntity());
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getFrom() == ExpeditionWorld.KEY && event.getEntity() instanceof ServerPlayer player) left(player);
    }

    /** Before every other mod: nobody dies, so nothing else has to hear of it. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!ExpeditionWorld.is(event.getEntity().level())) return;
        if (event.getEntity() instanceof ServerPlayer player) {
            ExpeditionRun run = of(player);
            if (run == null) return;
            event.setCanceled(true);
            run.fall(player);
        } else if (event.getSource().getEntity() instanceof ServerPlayer killer) {
            ExpeditionRun run = of(killer);
            if (run != null && run.isFoe(event.getEntity())) run.killed(event.getEntity());
        }
    }

    /** The prizes are the cards: monsters made on demand would be a farm. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (ExpeditionWorld.is(event.getEntity().level()) && !(event.getEntity() instanceof Player)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer hurt) || !(event.getSource().getEntity() instanceof ServerPlayer other) || hurt == other) return;
        ExpeditionRun run = of(hurt);
        if (run != null && run.has(other.getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity hurt = event.getEntity();
        if (!ExpeditionWorld.is(hurt.level())) return;
        DamageSource source = event.getSource();
        if (hurt instanceof ServerPlayer player) {
            ExpeditionRun run = of(player);
            if (run == null) return;
            if (source.getEntity() instanceof Mob && !DungeonGear.protects(player)) {
                player.displayClientMessage(Component.translatable("message.repalamod.expedition.gear").withStyle(ChatFormatting.RED), true);
                event.setAmount(Float.MAX_VALUE);
                return;
            }
            event.setAmount((float) (event.getAmount() * Math.pow(0.88D, run.boost(player, Boost.ARMOR))));
            int thorns = run.boost(player, Boost.THORNS);
            if (thorns > 0 && !stinging && source.getEntity() instanceof LivingEntity foe && foe != player) {
                stinging = true;
                try {
                    foe.hurt(player.damageSources().thorns(player), event.getAmount() * 0.4F * thorns);
                } finally {
                    stinging = false;
                }
            }
            return;
        }
        if (!(source.getEntity() instanceof ServerPlayer player)) return;
        ExpeditionRun run = of(player);
        if (run == null) return;
        float amount = event.getAmount() * (1.0F + 0.2F * run.boost(player, Boost.STRENGTH));
        if (player.getRandom().nextFloat() < 0.2F * run.boost(player, Boost.CRITICAL)) {
            amount *= 2.0F;
            player.crit(hurt);
        }
        if (run.boost(player, Boost.EXECUTION) > 0 && hurt.getHealth() - amount < hurt.getMaxHealth() * 0.2F && hurt.getMaxHealth() <= 100.0F) amount = Math.max(amount, hurt.getHealth() * 4.0F);
        event.setAmount(amount);
        int life = run.boost(player, Boost.LIFESTEAL), frost = run.boost(player, Boost.FROST);
        if (life > 0) player.heal(Math.min(4.0F, amount * 0.08F * life));
        if (frost > 0) hurt.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, frost));
    }

    // --- The rooms stay as they are ----------------------------------------------------------------------------------

    private static boolean free(Player player) {
        return player.isCreative() || player.isSpectator();
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!ExpeditionWorld.is(event.getPlayer().level()) || free(event.getPlayer())) return;
        event.setCanceled(true);
        ExpeditionRun run = of(event.getPlayer());
        if (run != null && event.getState().getBlock() instanceof JarBlock && event.getPlayer() instanceof ServerPlayer player) run.jar(player, event.getPos());
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof Level level && ExpeditionWorld.is(level) && !(event.getEntity() instanceof Player player && free(player))) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBucket(FillBucketEvent event) {
        if (ExpeditionWorld.is(event.getLevel()) && !free(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (ExpeditionWorld.is(event.getLevel())) event.getAffectedBlocks().clear();
    }

    /** Pearls and fruits do not lead behind a closed door. */
    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent event) {
        if (event instanceof EntityTeleportEvent.TeleportCommand || event instanceof EntityTeleportEvent.SpreadPlayersCommand) return;
        if (!ExpeditionWorld.is(event.getEntity().level())) return;
        for (ExpeditionRun run : RUNS) if (run.room().inside().contains(event.getTarget())) return;
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player) || !ExpeditionWorld.is(event.getLevel())) return;
        ExpeditionRun run = of(player);
        if (run == null || !run.click(player, event.getPos())) return;
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTalk(PlayerInteractEvent.EntityInteract event) {
        if (!ExpeditionWorld.is(event.getLevel())) return;
        ExpeditionRun run = event.getHand() == InteractionHand.MAIN_HAND ? of(event.getEntity()) : null;
        if (run != null && event.getEntity() instanceof ServerPlayer player) run.talk(player, event.getTarget());
        if (event.getTarget() instanceof DungeonMerchantEntity) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }
}
