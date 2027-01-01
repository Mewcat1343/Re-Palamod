package net.mew.repalamod.content.faction;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.faction.Faction.Claim;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Protects the land of the factions, keeps allies from hurting each other, and counts the power. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class FactionEvents {
    /** One point in half an hour. */
    private static final int MINUTE = 1200;
    private static final double POWER_PER_MINUTE = 1.0D / 30.0D;

    private FactionEvents() {}

    static boolean on() {
        return Profiles.server().is(Toggle.FACTIONS);
    }

    /** Allies may open and use, only members may build. Moderators in creative mode do as they please. */
    public static boolean refuses(Player player, LevelAccessor accessor, BlockPos pos, boolean building) {
        if (!on() || !(accessor instanceof Level level) || level.getServer() == null || player.isCreative() && player.hasPermissions(2)) return false;
        Factions factions = Factions.of(level.getServer());
        Faction owner = factions.at(Claim.of(level, pos)), own = factions.of(player);
        return owner != null && owner != own && (building || own == null || !factions.allied(owner, own));
    }

    /** For what changes blocks without the events of the game. */
    public static boolean mayBuild(Player player, Level level, BlockPos pos) {
        return level.mayInteract(player, pos) && !refuses(player, level, pos, true);
    }

    /** A machine works in the land it stands in, not in the one of the neighbours. */
    public static boolean mayReach(Level level, BlockPos machine, BlockPos target) {
        if (!on() || level.getServer() == null) return true;
        Factions factions = Factions.of(level.getServer());
        Faction owner = factions.at(Claim.of(level, target));
        return owner == null || owner == factions.at(Claim.of(level, machine));
    }

    private static boolean stop(Player player, LevelAccessor level, BlockPos pos, boolean building) {
        if (!refuses(player, level, pos, building)) return false;
        Faction owner = Factions.of(((Level) level).getServer()).at(Claim.of((Level) level, pos));
        player.displayClientMessage(Component.translatable("faction.repalamod.their_land", owner.name).withStyle(ChatFormatting.RED), true);
        return true;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        FactionCommand.register(event.getDispatcher());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (stop(event.getPlayer(), event.getLevel(), event.getPos(), true)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player player && stop(player, event.getLevel(), event.getPos(), true)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onTrample(BlockEvent.FarmlandTrampleEvent event) {
        if (event.getEntity() instanceof Player player && refuses(player, event.getLevel(), event.getPos(), true)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBucket(FillBucketEvent event) {
        if (event.getTarget() instanceof net.minecraft.world.phys.BlockHitResult hit && hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS
                && (stop(event.getEntity(), event.getLevel(), hit.getBlockPos(), true) || stop(event.getEntity(), event.getLevel(), hit.getBlockPos().relative(hit.getDirection()), true))) event.setCanceled(true);
    }

    /** Refused as "nothing happened": what does not need the block, like throwing dynamite, still works. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide || !stop(event.getEntity(), event.getLevel(), event.getPos(), false)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.PASS);
        event.getEntity().inventoryMenu.sendAllDataToRemote(); // the client may have thought a block was placed
    }

    private static boolean belongings(Entity entity) {
        return entity instanceof HangingEntity || entity instanceof ArmorStand || entity instanceof Animal || entity instanceof AbstractVillager;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHit(AttackEntityEvent event) {
        if (belongings(event.getTarget()) && stop(event.getEntity(), event.getEntity().level(), event.getTarget().blockPosition(), false)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUseEntity(PlayerInteractEvent.EntityInteract event) {
        if (belongings(event.getTarget()) && stop(event.getEntity(), event.getLevel(), event.getTarget().blockPosition(), false)) event.setCanceled(true);
    }

    /** Raids with explosives are part of the game, unless the profile says otherwise. */
    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel().getServer() == null || !on() || Profiles.server().is(Toggle.CLAIM_EXPLOSIONS)) return;
        Factions factions = Factions.of(event.getLevel().getServer());
        event.getAffectedBlocks().removeIf(pos -> factions.at(Claim.of(event.getLevel(), pos)) != null);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer victim) || !(event.getSource().getEntity() instanceof ServerPlayer attacker) || victim == attacker || !on()) return;
        if (Factions.of(victim.server).friendly(victim, attacker)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && on()) Factions.of(player.server).changePower(player.getUUID(), -Factions.POWER_LOST_BY_DEATH);
    }

    /** The ramparts of the village. */
    @SubscribeEvent
    public static void onHurt(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !on() || event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Factions factions = Factions.of(player.server);
        Faction own = factions.of(player);
        if (own == null || own.village(Village.RAMPARTS) == 0 || factions.at(Claim.of(player.level(), player.blockPosition())) != own) return;
        event.setAmount(event.getAmount() * (1 - own.village(Village.RAMPARTS) * Village.RAMPARTS.gain / 100.0F));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % MINUTE != 0 || !on()) return;
        Factions factions = Factions.of(event.getServer());
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (factions.power(player.getUUID()) < Factions.maxPower()) factions.changePower(player.getUUID(), POWER_PER_MINUTE);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && on()) Factions.of(player.server).meet(player);
    }

    /** Says whose land one walks into. */
    @SubscribeEvent
    public static void onMove(EntityEvent.EnteringSection event) {
        if (!event.didChunkChange() || !(event.getEntity() instanceof ServerPlayer player) || player.connection == null || !on()) return;
        Factions factions = Factions.of(player.server);
        Faction from = factions.at(new Claim(player.level().dimension(), event.getOldPos().x(), event.getOldPos().z()));
        Faction to = factions.at(new Claim(player.level().dimension(), event.getNewPos().x(), event.getNewPos().z()));
        if (from == to) return;
        Faction own = factions.of(player);
        player.displayClientMessage(to == null ? Component.translatable("faction.repalamod.wilderness").withStyle(ChatFormatting.GRAY)
                : Component.translatable("faction.repalamod.territory", to.name).withStyle(to == own ? ChatFormatting.GREEN : own != null && factions.allied(own, to) ? ChatFormatting.AQUA : ChatFormatting.RED), true);
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        if (!FactionCommand.IN_FACTION_CHAT.contains(event.getPlayer().getUUID()) || !on()) return;
        Factions factions = Factions.of(event.getPlayer().server);
        Faction faction = factions.of(event.getPlayer());
        if (faction == null) return;
        event.setCanceled(true);
        factions.tell(faction, Component.translatable("faction.repalamod.chat", event.getPlayer().getGameProfile().getName(), event.getMessage()).withStyle(ChatFormatting.AQUA));
    }
}
