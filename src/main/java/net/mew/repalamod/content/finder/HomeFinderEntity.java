package net.mew.repalamod.content.finder;

import net.mew.repalamod.content.finder.HomeFinderBlock.Mode;
import net.mew.repalamod.content.golem.GolemItems;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.content.travel.Homes;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Sixteen findium thrown on it show the homes around. One each hour, from a hopper above, keeps the land of a locked one. */
public class HomeFinderEntity extends BlockEntity {
    public static final int SEARCH = 16;
    /** Ticks one findium protects for. */
    static final int HOUR = 72_000;

    @Nullable
    private UUID owner;
    private String ownerName = "";
    private List<String> allowed = new ArrayList<>();
    private boolean built, locked;
    private int findium;
    private long until;
    /** Those of the last search. */
    private final List<HomeGuardEntity> guards = new ArrayList<>();

    public HomeFinderEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.HOME_FINDER.get(), pos, state);
    }

    List<HomeGuardEntity> guards() {
        return guards;
    }

    void click(ServerPlayer player) {
        if (owner == null) owner = player.getUUID();
        boolean own = owner.equals(player.getUUID());
        if (own) ownerName = player.getGameProfile().getName();
        ItemStack held = player.getMainHandItem();
        if (own && held.isEmpty() && player.isShiftKeyDown()) {
            locked = !locked;
            player.sendSystemMessage(Component.translatable("message.repalamod.home_finder." + (locked ? "locked" : "unlocked")).withStyle(locked ? ChatFormatting.GREEN : ChatFormatting.RED));
        } else if (own && held.is(ModItems.TITANE_FASTSWORD.get()) && !built) {
            if (!player.isCreative()) held.shrink(1);
            built = true;
            level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1, 1.2F);
            player.sendSystemMessage(Component.translatable("message.repalamod.home_finder.built").withStyle(ChatFormatting.GREEN));
        } else if (own && held.is(ModItems.GUARDIAN_WHITELIST.get()) && !GolemItems.names(held).isEmpty()) {
            allowed = new ArrayList<>(GolemItems.names(held));
            if (!player.isCreative()) held.shrink(1);
            player.sendSystemMessage(Component.translatable("message.repalamod.home_finder.allowed").withStyle(ChatFormatting.GREEN));
        } else {
            describe(player);
            if (!own) player.displayClientMessage(Component.translatable("message.repalamod.home_finder.not_yours").withStyle(ChatFormatting.RED), true);
            else if (!built) player.displayClientMessage(Component.translatable("message.repalamod.home_finder.not_built", ModItems.TITANE_FASTSWORD.get().getDescription()).withStyle(ChatFormatting.RED), true);
        }
        refresh();
    }

    private void describe(ServerPlayer player) {
        int floors = HomeFinderBlock.floors(level, worldPosition);
        line(player, "owner", ownerName.isEmpty() ? "?" : ownerName);
        line(player, "friends", allowed.isEmpty() ? Component.translatable("message.repalamod.home_finder.nobody") : String.join(", ", allowed));
        line(player, "level", floors);
        line(player, "radius", HomeFinderBlock.radius(floors));
        line(player, "findium", findium + "/" + SEARCH);
        long left = Math.max(0, until - level.getGameTime()) / 20;
        line(player, "status", covered() ? Component.translatable("message.repalamod.home_finder.protected", String.format("%d:%02d", left / 60, left % 60)).withStyle(ChatFormatting.GREEN)
                : Component.translatable("message.repalamod.home_finder.open").withStyle(ChatFormatting.RED));
    }

    private static void line(ServerPlayer player, String key, Object value) {
        player.sendSystemMessage(Component.translatable("message.repalamod.home_finder.line." + key, value instanceof Component text ? text : Component.literal(value.toString()).withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY));
    }

    boolean covered() {
        return built && locked && until > level.getGameTime();
    }

    void tick() {
        if (level.getGameTime() % 10 != 0) return;
        // one search at a time
        guards.removeIf(Entity::isRemoved);
        if (!guards.isEmpty() || !built) return;
        collect();
        if (locked && until <= level.getGameTime()) burn();
        refresh();
    }

    private void collect() {
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(worldPosition).inflate(0.2, 0.5, 0.2), each -> each.getItem().is(ModItems.FINDIUM.get()))) {
            int taken = Math.min(SEARCH - findium, item.getItem().getCount());
            ItemStack left = item.getItem().copy();
            left.shrink(taken);
            if (left.isEmpty()) item.discard();
            else item.setItem(left);
            findium += taken;
            setChanged();
            if (findium < SEARCH) continue;
            findium = 0;
            search();
            return;
        }
    }

    private void burn() {
        if (!(level.getBlockEntity(worldPosition.above()) instanceof HopperBlockEntity hopper)) return;
        for (int i = 0; i < hopper.getContainerSize(); i++) {
            if (!hopper.getItem(i).is(ModItems.FINDIUM.get())) continue;
            hopper.removeItem(i, 1);
            until = level.getGameTime() + HOUR;
            return;
        }
    }

    private void search() {
        ServerLevel land = (ServerLevel) level;
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(land);
        if (bolt != null) {
            bolt.setVisualOnly(true);
            bolt.moveTo(worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5);
            land.addFreshEntity(bolt);
        }
        for (Homes.Found found : Homes.of(land.getServer()).around(land, worldPosition, HomeFinderBlock.radius(HomeFinderBlock.floors(land, worldPosition)), owner)) {
            HomeGuardEntity guard = ModEntities.HOME_GUARD.get().create(land);
            if (guard == null) continue;
            land.getChunk(found.pos());
            guard.stand(found);
            if (land.addFreshEntity(guard)) guards.add(guard);
        }
        ServerPlayer seeker = owner == null ? null : land.getServer().getPlayerList().getPlayer(owner);
        if (seeker == null) return;
        seeker.sendSystemMessage(guards.isEmpty() ? Component.translatable("message.repalamod.home_finder.nothing").withStyle(ChatFormatting.RED)
                : Component.translatable("message.repalamod.home_finder.found", guards.size()).withStyle(ChatFormatting.GOLD));
    }

    void close() {
        guards.forEach(Entity::discard);
        guards.clear();
    }

    /** Its look, and the land it keeps. */
    private void refresh() {
        setChanged();
        Mode mode = covered() ? Mode.PROTECTION : built ? Mode.SEARCHING : Mode.OFF;
        if (getBlockState().getValue(HomeFinderBlock.MODE) != mode) level.setBlockAndUpdate(worldPosition, getBlockState().setValue(HomeFinderBlock.MODE, mode));
        HomeShields shields = HomeShields.of((ServerLevel) level);
        if (mode == Mode.PROTECTION) shields.set(worldPosition, new HomeShields.Shield(owner, List.copyOf(allowed), HomeFinderBlock.radius(HomeFinderBlock.floors(level, worldPosition)), until));
        else shields.remove(worldPosition);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putString("OwnerName", ownerName);
        tag.put("Allowed", HomeShields.names(allowed));
        tag.putBoolean("Built", built);
        tag.putBoolean("Locked", locked);
        tag.putInt("Findium", findium);
        tag.putLong("Until", until);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        allowed = HomeShields.names(tag.getList("Allowed", Tag.TAG_STRING));
        built = tag.getBoolean("Built");
        locked = tag.getBoolean("Locked");
        findium = tag.getInt("Findium");
        until = tag.getLong("Until");
    }
}
