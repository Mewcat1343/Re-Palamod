package net.mew.repalamod.content.event;

import net.mew.repalamod.content.quest.SeasonPass;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.faction.Side;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.content.milestone.Milestones;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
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

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** What happens around the block of an event, until somebody wins or its time is over. */
public class EventEntity extends BlockEntity {
    /** Seconds alone near the flag, and how near. Blows for the totem. */
    public static final int HOLD = 90, RADIUS = 6, BLOWS = 120;
    /** Blocks between the pedestal and the holder of the egg, at most; further than the second one, a warning. */
    public static final int LEASH = 48, WARNED = 36;
    private static final long PRIZE = 400, SHARE = 100;
    private static final int GUARDED_FROM = 28;

    private long endsAt = Long.MAX_VALUE;
    private int progress;
    private boolean guarded, done;
    @Nullable
    private UUID holder;
    private String holderName = "";
    private final Set<UUID> guards = new HashSet<>();
    /** Blows of each player on the totem. */
    private final Map<UUID, Integer> blows = new HashMap<>();
    private final Map<UUID, Long> lastBlow = new HashMap<>();

    public EventEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.EVENT.get(), pos, state);
    }

    public EventKind kind() {
        return getBlockState().getValue(EventBlock.KIND);
    }

    void lasts(long until) {
        endsAt = until;
        setChanged();
    }

    static void tick(Level level, BlockPos pos, BlockState state, EventEntity place) {
        if (level.getGameTime() % 20 == 0 && level instanceof ServerLevel server) place.second(server);
    }

    void second(ServerLevel level) {
        if (!WorldEvents.of(level.getServer()).holds(worldPosition)) {
            stop(level);
            return;
        }
        if (level.getGameTime() >= endsAt) {
            end(level, null, List.of());
            return;
        }
        Vec3 middle = Vec3.atBottomCenterOf(worldPosition);
        List<ServerPlayer> players = level.players().stream().filter(player -> player.isAlive() && !player.isSpectator() && !player.isCreative()).toList();
        ParticleOptions sign = kind() == EventKind.METEOR ? ParticleTypes.LARGE_SMOKE : ParticleTypes.CAMPFIRE_SIGNAL_SMOKE;
        // seen from far away
        for (ServerPlayer player : level.players()) level.sendParticles(player, sign, true, middle.x, middle.y + 2, middle.z, 3, 0.2, 0.4, 0.2, 0.02);
        Guards.count(level, worldPosition, guards);
        switch (kind()) {
            case SUPPLY -> guard(level, players, middle);
            case HILL -> hold(level, players, middle);
            case EGG -> carry(level, players, middle);
            default -> { }
        }
        setChanged();
    }

    private static double flat(Entity entity, Vec3 middle) {
        return Math.hypot(entity.getX() - middle.x, entity.getZ() - middle.z);
    }

    /** The guards wait for the first visitors. */
    private void guard(ServerLevel level, List<ServerPlayer> players, Vec3 middle) {
        if (guarded || level.getDifficulty() == Difficulty.PEACEFUL) return;
        List<ServerPlayer> near = players.stream().filter(player -> player.position().distanceTo(middle) <= GUARDED_FROM).toList();
        if (near.isEmpty()) return;
        guarded = true;
        Guards.spawn(level, worldPosition, List.of(EntityType.PILLAGER, EntityType.VINDICATOR, EntityType.ZOMBIE, EntityType.SKELETON), Math.min(9, 4 + near.size()), 3, near, guards);
        sound(level, SoundEvents.RAID_HORN.value(), 4.0F, 1.0F);
    }

    private void hold(ServerLevel level, List<ServerPlayer> players, Vec3 middle) {
        for (int i = 0; i < 20; i++) {
            double angle = Math.PI * i / 10;
            level.sendParticles(holder == null ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.FLAME, middle.x + Math.cos(angle) * RADIUS, middle.y + 0.3, middle.z + Math.sin(angle) * RADIUS, 1, 0, 0, 0, 0);
        }
        List<ServerPlayer> inside = players.stream().filter(player -> flat(player, middle) <= RADIUS && Math.abs(player.getY() - middle.y) <= RADIUS).toList();
        if (inside.isEmpty()) {
            progress = Math.max(0, progress - 1);
        } else {
            Side side = Side.of(inside.get(0));
            if (!inside.stream().allMatch(player -> Side.together(player, side.id()))) {
                inside.forEach(player -> player.displayClientMessage(text("disputed").withStyle(ChatFormatting.LIGHT_PURPLE), true));
            } else if (progress > 0 && !Side.together(inside.get(0), holder)) {
                progress = Math.max(0, progress - 3);
            } else {
                holder = side.id();
                holderName = side.name();
                progress++;
                inside.forEach(player -> player.displayClientMessage(text("hold", HOLD - progress).withStyle(ChatFormatting.GOLD), true));
            }
        }
        if (progress == 0) holder = null;
        if (progress >= HOLD) end(level, holderName, inside);
    }

    // --- The egg -------------------------------------------------------------------------------------------------------

    private void carry(ServerLevel level, List<ServerPlayer> players, Vec3 middle) {
        if (holder == null) return;
        // dead, gone from the game, gone too far or through a portal: the egg comes back
        ServerPlayer carrier = players.stream().filter(player -> player.getUUID().equals(holder) && flat(player, middle) <= LEASH).findFirst().orElse(null);
        if (carrier == null) {
            hand(level, null);
            tell(level, text("egg.back"));
            return;
        }
        progress++;
        carrier.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
        level.sendParticles(ParticleTypes.DRAGON_BREATH, carrier.getX(), carrier.getY() + 2.3, carrier.getZ(), 12, 0.2, 0.2, 0.2, 0.01);
        boolean far = flat(carrier, middle) > WARNED;
        carrier.displayClientMessage((far ? text("egg.far") : text("hold", HOLD - progress)).withStyle(far ? ChatFormatting.RED : ChatFormatting.GOLD), true);
        if (progress >= HOLD) end(level, Side.of(carrier).name(), List.of(carrier));
    }

    /** Gives the egg to a player, or puts it back. The count starts again. */
    private void hand(ServerLevel level, @Nullable ServerPlayer player) {
        holder = player == null ? null : player.getUUID();
        holderName = player == null ? "" : player.getGameProfile().getName();
        progress = 0;
        level.setBlock(worldPosition, getBlockState().setValue(EventBlock.TAKEN, holder != null), Block.UPDATE_ALL);
        sound(level, holder == null ? SoundEvents.ENDER_EYE_DEATH : SoundEvents.ENDER_DRAGON_GROWL, 2.0F, 1.4F);
        setChanged();
    }

    /** Whoever beats the holder takes the egg. */
    void fell(ServerLevel level, ServerPlayer dead, ServerPlayer killer) {
        if (done || kind() != EventKind.EGG || !dead.getUUID().equals(holder) || killer == dead || killer.isCreative() || killer.isSpectator()) return;
        hand(level, killer);
        tell(level, text("egg.stolen", holderName, dead.getGameProfile().getName()));
    }

    private static void tell(ServerLevel level, MutableComponent message) {
        level.players().forEach(player -> player.sendSystemMessage(message.withStyle(ChatFormatting.LIGHT_PURPLE)));
    }

    /** A click with the hand: opens the crate or the core, takes the egg. */
    void touch(ServerPlayer player) {
        if (done) return;
        ServerLevel level = player.serverLevel();
        switch (kind()) {
            case HILL -> player.displayClientMessage(text("hill.help", HOLD), true);
            case TOTEM -> player.displayClientMessage(text("totem.help", BLOWS - progress), true);
            case EGG -> {
                if (player.isCreative() || player.isSpectator()) return;
                if (holder != null) {
                    player.displayClientMessage(text("egg.help", holderName), true);
                } else {
                    hand(level, player);
                    tell(level, text("egg.taken", holderName));
                }
            }
            default -> {
                if (kind() == EventKind.SUPPLY && !guarded && level.getDifficulty() != Difficulty.PEACEFUL) guard(level, List.of(player), Vec3.atBottomCenterOf(worldPosition));
                Guards.count(level, worldPosition, guards);
                if (guards.isEmpty()) {
                    end(level, player.getGameProfile().getName(), List.of(player));
                } else {
                    Guards.reveal(level, guards);
                    player.displayClientMessage(text("guards", guards.size()).withStyle(ChatFormatting.RED), true);
                }
            }
        }
    }

    /** A blow on the totem, four a second at most. */
    void strike(ServerPlayer player) {
        if (done || kind() != EventKind.TOTEM || player.isSpectator() || player.isCreative()) return;
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (now - lastBlow.getOrDefault(player.getUUID(), -5L) < 5) return;
        lastBlow.put(player.getUUID(), now);
        blows.merge(player.getUUID(), 1, Integer::sum);
        progress++;
        level.sendParticles(ParticleTypes.CRIT, worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, 8, 0.4, 0.5, 0.4, 0.2);
        sound(level, SoundEvents.STONE_HIT, 1.0F, 0.6F + 0.8F * progress / BLOWS);
        player.displayClientMessage(text("totem.left", BLOWS - progress).withStyle(ChatFormatting.GOLD), true);
        setChanged();
        if (progress < BLOWS) return;
        // the last blow takes the goods, the others who worked on it a share
        for (UUID id : blows.keySet()) {
            ServerPlayer helper = level.getServer().getPlayerList().getPlayer(id);
            if (helper != null && helper != player && blows.get(id) >= 10 && Economy.on()) Economy.reward(helper, SHARE);
        }
        end(level, Side.of(player).name(), List.of(player));
    }

    /** Without a winner the block only goes away. */
    private void end(ServerLevel level, @Nullable String winner, Collection<ServerPlayer> winners) {
        if (done) return;
        done = true;
        EventKind kind = kind();
        Guards.dismiss(level, guards);
        level.removeBlock(worldPosition, false);
        level.sendParticles(ParticleTypes.EXPLOSION, worldPosition.getX() + 0.5, worldPosition.getY() + 0.7, worldPosition.getZ() + 0.5, 2, 0.3, 0.3, 0.3, 0);
        if (winner != null) {
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition)).create(LootContextParamSets.CHEST);
            for (ItemStack stack : level.getServer().getLootData().getLootTable(kind.loot()).getRandomItems(params)) Block.popResource(level, worldPosition, stack);
            sound(level, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 1.0F);
            for (ServerPlayer player : winners) {
                player.giveExperiencePoints(80);
                if (Economy.on()) Economy.reward(player, PRIZE);
                SeasonPass.earn(player, 50);
                Milestones.reach(player, "world_event");
            }
        }
        WorldEvents.of(level.getServer()).over(level, worldPosition, kind, winner);
    }

    /** Stopped by an operator, or by the event itself. */
    void stop(ServerLevel level) {
        done = true;
        Guards.dismiss(level, guards);
        level.removeBlock(worldPosition, false);
    }

    private void sound(ServerLevel level, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
    }

    static MutableComponent text(String key, Object... values) {
        return Component.translatable("event.repalamod." + key, values);
    }

    public int progress() {
        return progress;
    }

    public int guards() {
        return guards.size();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("EndsAt", endsAt);
        tag.putInt("Progress", progress);
        tag.putBoolean("Guarded", guarded);
        if (holder != null) {
            tag.putUUID("Holder", holder);
            tag.putString("HolderName", holderName);
        }
        CompoundTag list = new CompoundTag();
        int i = 0;
        for (UUID id : guards) list.putUUID("" + i++, id);
        tag.put("Guards", list);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        endsAt = tag.contains("EndsAt") ? tag.getLong("EndsAt") : Long.MAX_VALUE;
        progress = tag.getInt("Progress");
        guarded = tag.getBoolean("Guarded");
        holder = tag.hasUUID("Holder") ? tag.getUUID("Holder") : null;
        holderName = tag.getString("HolderName");
        guards.clear();
        CompoundTag list = tag.getCompound("Guards");
        for (String key : list.getAllKeys()) guards.add(list.getUUID(key));
    }
}
