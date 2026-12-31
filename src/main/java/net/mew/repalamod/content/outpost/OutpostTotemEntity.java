package net.mew.repalamod.content.outpost;

import net.mew.repalamod.content.quest.SeasonPass;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.faction.Side;
import net.mew.repalamod.content.event.Guards;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * An outpost to conquer: a side that stays alone near the totem and beats its three waves owns the place, and comes back
 * for the goods it gathers. A side is a faction with its allies, or a player without one.
 */
public class OutpostTotemEntity extends BlockEntity {
    /** Seconds alone near the totem. */
    public static final int CONQUEST = 90;
    public static final int RADIUS = 8, MAX_GOODS = 3;
    /** Ticks: how long nobody can take the place again, and how long the goods take to gather. */
    public static final long PEACE = 12_000, HARVEST = 24_000;
    public static final ResourceLocation GOODS = RepalamodMod.id("outpost/goods");
    private static final long PRIZE = 300;
    private static final int SEEN_FROM = 24;
    /** The totems the server has in memory: the places where nobody builds. */
    private static final Map<Level, Set<BlockPos>> LOADED = new WeakHashMap<>();

    @Nullable
    private UUID owner, attacker;
    private String ownerName = "", attackerName = "";
    private int progress, waves, goods;
    private long peaceUntil, nextGoods;
    private final Set<UUID> guards = new HashSet<>();
    private final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_6);

    public OutpostTotemEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.OUTPOST_TOTEM.get(), pos, state);
    }

    /** Whether a totem stands within that distance, on the map. */
    public static boolean near(Level level, BlockPos pos, int distance) {
        for (BlockPos totem : LOADED.getOrDefault(level, Set.of())) {
            if (Math.abs(totem.getX() - pos.getX()) <= distance && Math.abs(totem.getZ() - pos.getZ()) <= distance && Math.abs(totem.getY() - pos.getY()) <= 16) return true;
        }
        return false;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) LOADED.computeIfAbsent(level, key -> new HashSet<>()).add(worldPosition);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        bar.removeAllPlayers();
        if (level != null && LOADED.containsKey(level)) LOADED.get(level).remove(worldPosition);
    }

    // --- Each second -------------------------------------------------------------------------------------------------

    static void tick(Level level, BlockPos pos, BlockState state, OutpostTotemEntity totem) {
        if (level.getGameTime() % 20 == 0 && level instanceof ServerLevel server) totem.second(server);
    }

    void second(ServerLevel level) {
        long now = level.getGameTime();
        gather(now);
        List<ServerPlayer> all = level.players().stream().filter(player -> player.isAlive() && !player.isSpectator() && !player.isCreative()).toList();
        Vec3 middle = Vec3.atBottomCenterOf(worldPosition);
        List<ServerPlayer> inside = all.stream().filter(player -> flat(player, middle) <= RADIUS && Math.abs(player.getY() - middle.y) <= RADIUS).toList();
        List<ServerPlayer> rivals = inside.stream().filter(player -> !Side.together(player, owner)).toList();
        Guards.count(level, worldPosition, guards);

        boolean open = Profiles.server().is(Toggle.OUTPOSTS) && now >= peaceUntil && level.getDifficulty() != Difficulty.PEACEFUL;
        boolean disputed = false;
        if (!open || rivals.isEmpty()) {
            progress = Math.max(0, progress - 2);
        } else {
            Side side = Side.of(rivals.get(0));
            disputed = rivals.size() < inside.size() || rivals.stream().anyMatch(player -> !Side.together(player, side.id()));
            if (!disputed && progress > 0 && !rivals.stream().allMatch(player -> Side.together(player, attacker))) progress = Math.max(0, progress - 3);
            else if (!disputed) push(level, side, rivals);
        }
        if (progress == 0 && attacker != null) {
            attacker = null;
            attackerName = "";
            waves = 0;
            Guards.dismiss(level, guards);
        }
        show(level, all, middle, disputed);
        setChanged();
    }

    private void push(ServerLevel level, Side side, List<ServerPlayer> attackers) {
        if (attacker == null) {
            attacker = side.id();
            attackerName = side.name();
        }
        // The place only falls once its guards are dead.
        if (progress < CONQUEST - 1 || guards.isEmpty()) progress++;
        else Guards.reveal(level, guards);
        // Each wave comes once: walking in and out of the circle does not call it again.
        if (progress < CONQUEST && progress > waves * (CONQUEST / 3)) wave(level, waves++, attackers);
        if (progress >= CONQUEST) conquer(level, attackers);
    }

    private void wave(ServerLevel level, int number, List<ServerPlayer> attackers) {
        List<EntityType<? extends Mob>> kinds = new ArrayList<>(List.of(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.PILLAGER));
        if (number > 0) kinds.add(EntityType.VINDICATOR);
        if (number > 1) kinds.add(EntityType.WITHER_SKELETON);
        int count = 3 + number + Math.min(6, 2 * (attackers.size() - 1));
        Guards.spawn(level, worldPosition, kinds, count, RADIUS - 1, attackers, guards);
        sound(level, SoundEvents.RAID_HORN.value(), 4.0F, 1.0F);
        attackers.forEach(player -> player.displayClientMessage(text("wave", number + 1).withStyle(ChatFormatting.GOLD), true));
    }

    private void conquer(ServerLevel level, List<ServerPlayer> winners) {
        String before = ownerName;
        owner = attacker;
        ownerName = attackerName;
        attacker = null;
        attackerName = "";
        progress = waves = 0;
        long now = level.getGameTime();
        peaceUntil = now + PEACE;
        nextGoods = now + HARVEST;
        goods = 1;
        guards.clear();
        level.setBlock(worldPosition, getBlockState().setValue(OutpostTotemBlock.HELD, true), 3);
        sound(level, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 1.0F);
        for (ServerPlayer player : winners) {
            player.giveExperiencePoints(60);
            if (Economy.on()) Economy.reward(player, PRIZE);
            SeasonPass.earn(player, 60);
            Milestones.reach(player, "outpost");
        }
        MutableComponent news = before.isEmpty() ? text("conquered", ownerName, worldPosition.getX(), worldPosition.getZ()) : text("taken", ownerName, before, worldPosition.getX(), worldPosition.getZ());
        level.getServer().getPlayerList().broadcastSystemMessage(news.withStyle(ChatFormatting.GOLD), false);
    }

    /** Counted from the clock of the world: it also works while nobody is around. */
    private void gather(long now) {
        if (owner == null) return;
        while (now >= nextGoods && goods < MAX_GOODS) {
            goods++;
            nextGoods += HARVEST;
        }
        if (goods >= MAX_GOODS) nextGoods = now + HARVEST;
    }

    // --- The owner -----------------------------------------------------------------------------------------------------

    void talk(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (!Profiles.server().is(Toggle.OUTPOSTS)) {
            player.displayClientMessage(Component.translatable("message.repalamod.disabled"), true);
            return;
        }
        gather(now);
        if (owner == null) {
            player.displayClientMessage(text("free", CONQUEST), true);
        } else if (!owner.equals(Side.of(player).id()) && !owner.equals(player.getUUID())) {
            player.displayClientMessage(now < peaceUntil ? text("peace", ownerName, minutes(peaceUntil - now)) : text("theirs", ownerName), true);
        } else if (goods == 0) {
            player.displayClientMessage(text("no_goods", minutes(nextGoods - now)), true);
        } else {
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition)).withLuck(player.getLuck()).create(LootContextParamSets.CHEST);
            for (; goods > 0; goods--) {
                for (ItemStack stack : level.getServer().getLootData().getLootTable(GOODS).getRandomItems(params)) Block.popResource(level, worldPosition.above(), stack);
            }
            sound(level, SoundEvents.PLAYER_LEVELUP, 1.0F, 0.8F);
            player.displayClientMessage(text("goods_taken", minutes(nextGoods - now)), true);
            setChanged();
        }
    }

    private static long minutes(long ticks) {
        return Math.max(1, (ticks + 1199) / 1200);
    }

    // --- What is seen --------------------------------------------------------------------------------------------------

    private void show(ServerLevel level, List<ServerPlayer> all, Vec3 middle, boolean disputed) {
        boolean war = attacker != null;
        ParticleOptions mark = war ? ParticleTypes.FLAME : ParticleTypes.HAPPY_VILLAGER;
        if (war || owner != null) {
            for (int i = 0; i < 24; i++) {
                double angle = Math.PI * i / 12;
                double x = middle.x + Math.cos(angle) * RADIUS, z = middle.z + Math.sin(angle) * RADIUS;
                level.sendParticles(mark, x, middle.y + 0.2, z, 1, 0, 0, 0, 0);
            }
        }
        List<ServerPlayer> near = all.stream().filter(player -> flat(player, middle) <= SEEN_FROM && Math.abs(player.getY() - middle.y) <= SEEN_FROM).toList();
        for (ServerPlayer player : List.copyOf(bar.getPlayers())) if (!near.contains(player)) bar.removePlayer(player);
        bar.setName(disputed ? text("bar.disputed") : war ? progress >= CONQUEST - 1 ? text("bar.guards", guards.size()) : text("bar.attack", attackerName, CONQUEST - progress)
                : owner != null ? text("bar.held", ownerName) : text("bar.free"));
        bar.setColor(disputed ? BossEvent.BossBarColor.PURPLE : war ? BossEvent.BossBarColor.RED : owner != null ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.YELLOW);
        bar.setProgress(war ? Math.min(1.0F, progress / (float) CONQUEST) : owner != null ? 1.0F : 0.0F);
        near.forEach(bar::addPlayer);
    }

    private static double flat(Entity entity, Vec3 middle) {
        return Math.hypot(entity.getX() - middle.x, entity.getZ() - middle.z);
    }

    private void sound(ServerLevel level, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
    }

    private static MutableComponent text(String key, Object... values) {
        return Component.translatable("outpost.repalamod." + key, values);
    }

    // --- Read by the tests and saved -------------------------------------------------------------------------------------

    public String ownerName() {
        return ownerName;
    }

    public int progress() {
        return progress;
    }

    public int goods() {
        return goods;
    }

    public Set<UUID> guards() {
        return Set.copyOf(guards);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (owner != null) {
            tag.putUUID("Owner", owner);
            tag.putString("OwnerName", ownerName);
        }
        if (attacker != null) {
            tag.putUUID("Attacker", attacker);
            tag.putString("AttackerName", attackerName);
        }
        tag.putInt("Progress", progress);
        tag.putInt("Waves", waves);
        tag.putInt("Goods", goods);
        tag.putLong("PeaceUntil", peaceUntil);
        tag.putLong("NextGoods", nextGoods);
        ListTag list = new ListTag();
        guards.forEach(id -> list.add(NbtUtils.createUUID(id)));
        tag.put("Guards", list);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        attacker = tag.hasUUID("Attacker") ? tag.getUUID("Attacker") : null;
        attackerName = tag.getString("AttackerName");
        progress = tag.getInt("Progress");
        waves = tag.getInt("Waves");
        goods = tag.getInt("Goods");
        peaceUntil = tag.getLong("PeaceUntil");
        nextGoods = tag.getLong("NextGoods");
        guards.clear();
        for (Tag entry : tag.getList("Guards", Tag.TAG_INT_ARRAY)) guards.add(NbtUtils.loadUUID(entry));
    }
}
