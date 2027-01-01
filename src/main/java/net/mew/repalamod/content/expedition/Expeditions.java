package net.mew.repalamod.content.expedition;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.dungeon.JarBlock;
import net.mew.repalamod.content.milestone.Milestones;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The dungeons under way, their rules and what each player keeps of them. */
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

    /** The guardian a monster serves, null for one that is not of the dungeon of this player. */
    @Nullable
    public static BossKind sideOf(Entity foe, Entity player) {
        ExpeditionRun run = RUNS.isEmpty() ? null : of(player);
        return run != null && run.isFoe(foe) ? run.dungeon : null;
    }

    /** The dungeon under way around a place. */
    @Nullable
    static ExpeditionRun at(LevelAccessor level, BlockPos pos) {
        for (ExpeditionRun run : RUNS) if (!run.isOver() && run.level == level && run.site.holds(pos)) return run;
        return null;
    }

    /** The doors will close on the team. */
    public static ExpeditionRun start(List<ServerPlayer> team, ServerLevel level, Site site, int difficulty) {
        for (Hall hall : site.halls()) for (Monster wild : level.getEntitiesOfClass(Monster.class, hall.inside(), foe -> !foe.isPersistenceRequired())) wild.discard();
        for (ServerPlayer player : team) if (of(player) != null) of(player).forget(player);
        ExpeditionRun run = new ExpeditionRun(level, site, difficulty, team, RandomSource.create().nextLong());
        RUNS.add(run);
        for (ServerPlayer player : team) {
            player.closeContainer();
            Milestones.reach(player, "expedition_gate");
        }
        return run;
    }

    /** Doors open, chests in chains, nobody left of the last fight. */
    static void release(ServerLevel level, Site site) {
        site.openAll(level);
        site.last().lock(level, true);
        for (Hall hall : site.halls()) for (Entity left : level.getEntities((Entity) null, hall.inside().inflate(3), entity -> entity.getTags().contains(ExpeditionRun.FOE))) left.discard();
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

    /** Dungeons used to be a dimension of their own: whoever left the game in it gets back home, with the prizes that waited there. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag data = data(player), home = data.getCompound(HOME);
        if (!data.contains(HOME) && !data.contains(GIFTS)) return;
        ServerLevel level = home.contains("Dimension") ? player.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(home.getString("Dimension")))) : null;
        if (level != null) player.teleportTo(level, home.getDouble("X"), home.getDouble("Y"), home.getDouble("Z"), home.getFloat("Turn"), 0.0F);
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

    /** Before every other mod: nobody dies, so nothing else has to hear of it. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (RUNS.isEmpty()) return;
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
        if (event.getEntity().getTags().contains(ExpeditionRun.FOE)) event.setCanceled(true);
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
        if (RUNS.isEmpty()) return;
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
        if (run == null || !run.isFoe(hurt)) return;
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

    // --- The hall stays as it is ----------------------------------------------------------------------------------

    static boolean free(Player player) {
        return player.isCreative() || player.isSpectator();
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        ExpeditionRun run = free(event.getPlayer()) ? null : at(event.getLevel(), event.getPos());
        if (run == null) return;
        event.setCanceled(true);
        if (event.getState().getBlock() instanceof JarBlock && event.getPlayer() instanceof ServerPlayer player) run.jar(player, event.getPos());
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (at(event.getLevel(), event.getPos()) != null && !(event.getEntity() instanceof Player player && free(player))) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBucket(FillBucketEvent event) {
        if (event.getTarget() instanceof BlockHitResult hit && at(event.getLevel(), hit.getBlockPos()) != null && !free(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (!RUNS.isEmpty()) event.getAffectedBlocks().removeIf(pos -> at(event.getLevel(), pos) != null);
    }

    /** Only its own monsters fight in a dungeon. */
    @SubscribeEvent
    public static void onSpawn(MobSpawnEvent.PositionCheck event) {
        if (!RUNS.isEmpty() && event.getSpawnType() == MobSpawnType.NATURAL && at(event.getLevel().getLevel(), event.getEntity().blockPosition()) != null) event.setResult(Event.Result.DENY);
    }

    /** Pearls and fruits do not lead behind a closed door. */
    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent event) {
        if (event instanceof EntityTeleportEvent.TeleportCommand || event instanceof EntityTeleportEvent.SpreadPlayersCommand) return;
        ExpeditionRun from = of(event.getEntity()), to = at(event.getEntity().level(), BlockPos.containing(event.getTarget()));
        if (from == null || from.phase() == ExpeditionRun.Phase.END ? to != null && to != from : !from.site.inside(event.getTarget())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player) || RUNS.isEmpty()) return;
        ExpeditionRun run = of(player);
        if (run == null || !run.click(player, event.getPos())) return;
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTalk(PlayerInteractEvent.EntityInteract event) {
        if (RUNS.isEmpty()) return;
        ExpeditionRun run = event.getHand() == InteractionHand.MAIN_HAND ? of(event.getEntity()) : null;
        if (run != null && event.getEntity() instanceof ServerPlayer player) run.talk(player, event.getTarget());
        if (event.getTarget() instanceof DungeonMerchantEntity) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }
}
