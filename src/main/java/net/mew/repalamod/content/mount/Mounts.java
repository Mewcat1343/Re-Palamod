package net.mew.repalamod.content.mount;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.tool.HammerMiningZone;
import net.mew.repalamod.content.travel.Combat;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.mew.repalamod.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** The mount each player has equipped: it is kept with the player, called and sent back, fed, and it learns with its owner. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Mounts {
    public static final int SLOTS = MountKind.DANCAROK.slots, HORN = SLOTS;
    /** Ticks without moving before a mount comes or goes. */
    private static final int CALL = 60;
    private static final String MOUNT = "repalamod_mount", ITEMS = "repalamod_mount_items";
    private static final Map<UUID, Rider> RIDERS = new HashMap<>();
    /** What the client does with the news. */
    public static Consumer<Sync> onSync = sync -> {};

    /** What the windows ask for. */
    public enum Action { SHOW, CALL, FEED, INVENTORY, RENAME, SHARE, DIG, REST, STABLE_ADD, STABLE_TAKE, STABLE_EQUIP, STABLE_STORE, STABLE_FEED, STABLE_HEAL }

    public record Ask(Action action, String text, int number, BlockPos pos) {
        public Ask(FriendlyByteBuf buffer) {
            this(buffer.readEnum(Action.class), buffer.readUtf(64), buffer.readVarInt(), buffer.readBlockPos());
        }

        public void write(FriendlyByteBuf buffer) {
            buffer.writeEnum(action).writeUtf(text, 64).writeVarInt(number).writeBlockPos(pos);
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player != null) answer(player, this);
            });
            context.get().setPacketHandled(true);
        }
    }

    /** The equipped mount, empty without one, and the stable whose window opens. */
    public record Sync(CompoundTag mount, boolean out, boolean calling, @Nullable BlockPos stable) {
        public Sync(FriendlyByteBuf buffer) {
            this(buffer.readNbt(), buffer.readBoolean(), buffer.readBoolean(), buffer.readNullable(FriendlyByteBuf::readBlockPos));
        }

        public void write(FriendlyByteBuf buffer) {
            buffer.writeNbt(mount).writeBoolean(out).writeBoolean(calling);
            buffer.writeNullable(stable, FriendlyByteBuf::writeBlockPos);
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> onSync.accept(this));
            context.get().setPacketHandled(true);
        }
    }

    private static final class Rider {
        @Nullable
        private MountData mount;
        @Nullable
        private MountEntity out;
        private final SimpleContainer items = new SimpleContainer(SLOTS + 1);
        private int calling;
        @Nullable
        private Vec3 from;
        private boolean dirty;
        private float rest;
    }

    private Mounts() {}

    public static void register() {
        RepalamodMod.addNetworkMessage(Ask.class, Ask::write, Ask::new, Ask::handle);
        RepalamodMod.addNetworkMessage(Sync.class, Sync::write, Sync::new, Sync::handle);
    }

    // --- What is kept with the player --------------------------------------------------------------------------------

    private static Rider rider(ServerPlayer player) {
        return RIDERS.computeIfAbsent(player.getUUID(), id -> {
            Rider rider = new Rider();
            CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            if (kept.contains(MOUNT)) rider.mount = MountData.load(kept.getCompound(MOUNT));
            NonNullList<ItemStack> items = NonNullList.withSize(SLOTS + 1, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(kept.getCompound(ITEMS), items);
            for (int i = 0; i < items.size(); i++) rider.items.setItem(i, items.get(i));
            rider.items.addListener(container -> {
                rider.dirty = true;
                if (rider.out != null) rider.out.wear(rider.items.getItem(HORN));
            });
            return rider;
        });
    }

    private static void keep(ServerPlayer player, Rider rider) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (rider.out != null && rider.out.isAlive() && rider.mount != null) rider.mount.health = rider.out.getHealth();
        if (rider.mount == null) kept.remove(MOUNT);
        else kept.put(MOUNT, rider.mount.save());
        NonNullList<ItemStack> items = NonNullList.withSize(SLOTS + 1, ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) items.set(i, rider.items.getItem(i));
        kept.put(ITEMS, ContainerHelper.saveAllItems(new CompoundTag(), items));
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        rider.dirty = false;
    }

    @Nullable
    public static MountData mount(ServerPlayer player) {
        return rider(player).mount;
    }

    @Nullable
    public static MountEntity out(ServerPlayer player) {
        return rider(player).out;
    }

    public static SimpleContainer items(ServerPlayer player) {
        return rider(player).items;
    }

    static ItemStack horn(ServerPlayer player) {
        return rider(player).items.getItem(HORN);
    }

    /** False when there is one already. */
    public static boolean equip(ServerPlayer player, MountData data) {
        Rider rider = rider(player);
        if (rider.mount != null) return false;
        rider.mount = data;
        keep(player, rider);
        sync(player, null);
        return true;
    }

    /** Gives the equipped mount back, for the stable. */
    @Nullable
    static MountData release(ServerPlayer player) {
        Rider rider = rider(player);
        dismiss(player, rider);
        MountData data = rider.mount;
        rider.mount = null;
        // the next mount may have fewer bags: what this one carried goes back to its owner
        for (ItemStack stack : rider.items.removeAllItems()) player.getInventory().placeItemBackInInventory(stack);
        keep(player, rider);
        sync(player, null);
        return data;
    }

    public static void sync(ServerPlayer player, @Nullable BlockPos stable) {
        Rider rider = rider(player);
        if (rider.out != null && rider.mount != null) rider.mount.health = rider.out.getHealth();
        RepalamodMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), new Sync(rider.mount == null ? new CompoundTag() : rider.mount.save(), rider.out != null, rider.calling > 0, stable));
    }

    static void tell(ServerPlayer player, String what, ChatFormatting color, Object... values) {
        player.displayClientMessage(Component.translatable("mount.repalamod." + what, values).withStyle(color), true);
    }

    // --- Requests ----------------------------------------------------------------------------------------------------

    public static void answer(ServerPlayer player, Ask ask) {
        if (!Profiles.server().is(Toggle.MOUNTS)) return;
        Rider rider = rider(player);
        MountData mount = rider.mount;
        if (ask.action.name().startsWith("STABLE_")) {
            if (player.level().isLoaded(ask.pos) && player.distanceToSqr(ask.pos.getCenter()) < 100 && player.level().getBlockEntity(ask.pos) instanceof BarnBlock.Entity stable) stable.answer(player, ask);
            return;
        }
        if (mount == null) {
            if (ask.action == Action.SHOW) sync(player, null);
            return;
        }
        switch (ask.action) {
            case CALL -> call(player, rider);
            case FEED -> feed(player, mount, ask.number);
            case INVENTORY -> {
                if (rider.out == null) tell(player, "not_out", ChatFormatting.RED);
                else if (mount.slots() == 0 && mount.kind != MountKind.DANCAROK) tell(player, "no_slot", ChatFormatting.RED);
                else {
                    int slots = mount.slots();
                    boolean horn = mount.kind == MountKind.DANCAROK;
                    NetworkHooks.openScreen(player, new SimpleMenuProvider((id, inventory, who) -> new MountMenu(id, inventory, rider.items, slots, horn), mount.title()), buffer -> buffer.writeVarInt(slots).writeBoolean(horn));
                }
            }
            case RENAME -> {
                String name = ask.text.strip();
                if (name.length() < 4 || name.length() > 16) tell(player, "name", ChatFormatting.RED);
                else {
                    mount.name = name;
                    if (rider.out != null) rider.out.update(mount);
                    rider.dirty = true;
                }
            }
            case SHARE -> {
                mount.shared = Math.max(0, Math.min(100, ask.number));
                rider.dirty = true;
            }
            case DIG, REST -> {
                if (rider.out == null || player.getVehicle() != rider.out) return;
                if (ask.action == Action.DIG && !(horn(player).getItem() instanceof HornItem)) tell(player, "no_horn", ChatFormatting.RED);
                else rider.out.digs(ask.action == Action.DIG);
                return;
            }
            default -> {}
        }
        sync(player, null);
    }

    /** One kibble, or as many as it can eat. */
    static void feed(ServerPlayer player, MountData mount, int all) {
        int eaten = 0, most = all > 0 ? 64 : 1;
        while (eaten < most && mount.food < MountData.MAX_FOOD && spend(player, ModItems.PET_SNACK.get().getDefaultInstance())) {
            mount.food = Math.min(MountData.MAX_FOOD, mount.food + MountData.KIBBLE);
            eaten++;
        }
        if (eaten == 0) tell(player, mount.food >= MountData.MAX_FOOD ? "full" : "no_kibble", ChatFormatting.RED);
        else player.level().playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8F, 1.0F);
        rider(player).dirty = true;
    }

    /** Takes one item out of the inventory, except in creative. */
    static boolean spend(ServerPlayer player, ItemStack wanted) {
        if (player.getAbilities().instabuild) return true;
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.is(wanted.getItem())) continue;
            stack.shrink(1);
            return true;
        }
        if (!player.getOffhandItem().is(wanted.getItem())) return false;
        player.getOffhandItem().shrink(1);
        return true;
    }

    // --- Coming and going --------------------------------------------------------------------------------------------

    private static void call(ServerPlayer player, Rider rider) {
        MountData mount = rider.mount;
        if (rider.calling > 0) return;
        if (rider.out == null) {
            String no = mount.level() < MountData.SUMMON_LEVEL ? "young" : mount.food <= 0 ? "hungry" : mount.wounded ? "wounded" : Combat.fights(player) ? "combat" : player.isPassenger() ? "riding" : null;
            if (no != null) {
                tell(player, no, ChatFormatting.RED, MountData.SUMMON_LEVEL);
                return;
            }
        }
        rider.calling = CALL;
        rider.from = player.position();
        tell(player, "stay", ChatFormatting.YELLOW);
    }

    /** At once: the commands and the tests use it too. */
    public static boolean summon(ServerPlayer player) {
        Rider rider = rider(player);
        if (rider.mount == null || rider.out != null) return false;
        ServerLevel level = player.serverLevel();
        MountEntity mount = ModEntities.MOUNTS.get(rider.mount.kind).get().create(level);
        if (mount == null) return false;
        Vec3 place = null;
        for (int i = 0; i < 9 && place == null; i++) {
            Vec3 near = i == 0 ? player.position() : player.position().add(Vec3.directionFromRotation(0, player.getYRot() + (i - 1) * 45).scale(2.2D));
            if (level.noCollision(mount, mount.getDimensions(mount.getPose()).makeBoundingBox(near).deflate(0.05D))) place = near;
        }
        if (place == null) {
            tell(player, "no_room", ChatFormatting.RED);
            return false;
        }
        mount.moveTo(place.x, place.y, place.z, player.getYRot(), 0);
        mount.belongTo(player, rider.mount);
        mount.wear(rider.items.getItem(HORN));
        rider.out = mount;
        level.addFreshEntity(mount);
        level.playSound(null, mount.blockPosition(), ModSounds.MOUNT_SUMMON.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        sparks(mount);
        return true;
    }

    private static void dismiss(ServerPlayer player, Rider rider) {
        rider.calling = 0;
        MountEntity mount = rider.out;
        rider.out = null;
        if (mount == null) return;
        if (rider.mount != null && mount.isAlive()) rider.mount.health = Math.max(1, mount.getHealth());
        mount.ejectPassengers();
        mount.level().playSound(null, mount.blockPosition(), ModSounds.MOUNT_UNSUMMON.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        sparks(mount);
        mount.discard();
        rider.dirty = true;
        if (player.containerMenu instanceof MountMenu) player.closeContainer();
    }

    public static void dismiss(ServerPlayer player) {
        dismiss(player, rider(player));
        sync(player, null);
    }

    static void sparks(Entity mount) {
        if (mount.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.WITCH, mount.getX(), mount.getY() + mount.getBbHeight() / 2, mount.getZ(), 60, mount.getBbWidth() / 2, mount.getBbHeight() / 2, mount.getBbWidth() / 2, 0.1D);
    }

    /** Its owner keeps it, but wounded; what it carried falls. The horn stays. */
    static void killed(MountEntity mount) {
        for (ServerPlayer player : mount.getServer().getPlayerList().getPlayers()) {
            if (!mount.isOwner(player)) continue;
            Rider rider = rider(player);
            if (rider.out != mount) return;
            rider.out = null;
            if (rider.mount != null) {
                rider.mount.health = 0;
                rider.mount.wounded = true;
            }
            for (int i = 0; i < SLOTS; i++) mount.spawnAtLocation(rider.items.removeItemNoUpdate(i));
            keep(player, rider);
            if (player.containerMenu instanceof MountMenu) player.closeContainer();
            player.sendSystemMessage(Component.translatable("mount.repalamod.killed", mount.getDisplayName()).withStyle(ChatFormatting.RED));
            sync(player, null);
        }
    }

    // --- Effort ------------------------------------------------------------------------------------------------------

    static void tire(ServerPlayer player, int food) {
        Rider rider = rider(player);
        if (rider.mount == null || player.getAbilities().instabuild) return;
        rider.mount.food = Math.max(0, rider.mount.food - food);
        rider.dirty = true;
        if (rider.mount.food > 0) return;
        tell(player, "exhausted", ChatFormatting.RED);
        dismiss(player);
    }

    static void wearHorn(ServerPlayer player, MountEntity mount) {
        Rider rider = rider(player);
        ItemStack horn = rider.items.getItem(HORN);
        if (horn.isEmpty() || player.getAbilities().instabuild) return;
        horn.hurtAndBreak(1, player, broken -> tell(player, "horn_broken", ChatFormatting.RED));
        if (!horn.isEmpty() && horn.getMaxDamage() - horn.getDamageValue() == 50) tell(player, "horn_worn", ChatFormatting.YELLOW);
        rider.dirty = true;
        mount.wear(horn);
    }

    /** The experience of the block, or -1 when something forbids to break it. */
    static int breaks(ServerPlayer player, BlockPos pos) {
        return HammerMiningZone.alone(() -> ForgeHooks.onBlockBreakEvent(player.level(), player.gameMode.getGameModeForPlayer(), player, pos));
    }

    // --- Events ------------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        Rider rider = RIDERS.get(player.getUUID());
        if (rider == null) return;
        if (rider.calling > 0) {
            if (rider.from == null || player.position().distanceToSqr(rider.from) > 0.04D || !player.isAlive()) {
                rider.calling = 0;
                tell(player, "moved", ChatFormatting.RED);
                sync(player, null);
            } else if (--rider.calling == 0) {
                if (rider.out == null) summon(player);
                else dismiss(player, rider);
                sync(player, null);
            } else if (rider.calling % 4 == 0) {
                player.serverLevel().sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(), 12, 0.4D, 0.6D, 0.4D, 0.3D);
            }
        }
        if (rider.out != null && (rider.out.isRemoved() || rider.out.level() != player.level() || rider.out.distanceToSqr(player) > 128 * 128 || !Profiles.server().is(Toggle.MOUNTS))) dismiss(player);
        if (rider.dirty && player.tickCount % 20 == 0) {
            keep(player, rider);
            sync(player, null);
        }
    }

    /** A part of the experience goes to the mount instead of its owner. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onExperience(PlayerXpEvent.XpChange event) {
        if (event.getAmount() <= 0 || !(event.getEntity() instanceof ServerPlayer player) || !Profiles.server().is(Toggle.MOUNTS)) return;
        Rider rider = rider(player);
        if (rider.mount == null || rider.mount.shared == 0 || rider.mount.level() == MountData.MAX_LEVEL) return;
        // the part of a point that is left waits for the next one
        rider.rest += event.getAmount() * rider.mount.shared / 100.0F;
        int part = Math.min((int) rider.rest, event.getAmount());
        rider.rest -= part;
        if (part == 0) return;
        event.setAmount(event.getAmount() - part);
        rider.dirty = true;
        float before = rider.mount.maxHealth();
        if (!rider.mount.gain(part)) return;
        if (rider.out != null) {
            rider.out.update(rider.mount);
            rider.out.heal(rider.mount.maxHealth() - before);
        }
        player.sendSystemMessage(Component.translatable("mount.repalamod.level", rider.mount.title(), rider.mount.level()).withStyle(ChatFormatting.GREEN));
        player.level().playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
    }

    /** A rider breaks blocks as fast as on foot. */
    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (event.getEntity().getVehicle() instanceof MountEntity && !event.getEntity().onGround()) event.setNewSpeed(event.getNewSpeed() * 5);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player, null);
    }

    @SubscribeEvent
    public static void onSave(PlayerEvent.SaveToFile event) {
        if (event.getEntity() instanceof ServerPlayer player && RIDERS.containsKey(player.getUUID()) && rider(player).dirty) keep(player, rider(player));
    }

    /** Highest priority: before the player is written. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !RIDERS.containsKey(player.getUUID())) return;
        Rider rider = rider(player);
        dismiss(player, rider);
        keep(player, rider);
        RIDERS.remove(player.getUUID());
    }

    /** It does not go through the portals. */
    @SubscribeEvent
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof MountEntity mount && mount.isOwned()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        RIDERS.clear();
    }
}
