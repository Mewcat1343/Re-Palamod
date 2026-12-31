package net.mew.repalamod.content.lucky;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** The lucky blocks that are turning. The server draws; the screen of the player only shows it. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class LuckyOpenings {
    /** The reels turn for four seconds and the event stays five seconds on the screen; a screen that is gone gets no longer. */
    public static final int ROLL_TICKS = 80, SHOWN_TICKS = 100;
    private static final int GRACE = 40;
    private static final double REACH = 8.0D;

    /** To the client: shows the screen of the block. */
    public record Show(BlockPos pos) {
        Show(FriendlyByteBuf buffer) {
            this(buffer.readBlockPos());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeBlockPos(pos);
        }
    }

    /** To the client: the event that was drawn, by its place in the pool of the block. */
    public record Drawn(BlockPos pos, int event) {
        Drawn(FriendlyByteBuf buffer) {
            this(buffer.readBlockPos(), buffer.readVarInt());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeBlockPos(pos).writeVarInt(event);
        }
    }

    /** From the client: turns the reels, or lets the event happen. */
    public record Press(BlockPos pos, boolean open) {
        Press(FriendlyByteBuf buffer) {
            this(buffer.readBlockPos(), buffer.readBoolean());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeBlockPos(pos).writeBoolean(open);
        }
    }

    private record Opening(UUID player, LuckyEvent event, ResourceLocation rewards) {}

    public static Consumer<Show> onShow = message -> {};
    public static Consumer<Drawn> onDrawn = message -> {};
    private static final Map<GlobalPos, Opening> TURNING = new HashMap<>();

    private LuckyOpenings() {}

    public static void registerPackets() {
        RepalamodMod.addNetworkMessage(Show.class, Show::write, Show::new, (message, context) -> {
            context.get().enqueueWork(() -> onShow.accept(message));
            context.get().setPacketHandled(true);
        });
        RepalamodMod.addNetworkMessage(Drawn.class, Drawn::write, Drawn::new, (message, context) -> {
            context.get().enqueueWork(() -> onDrawn.accept(message));
            context.get().setPacketHandled(true);
        });
        RepalamodMod.addNetworkMessage(Press.class, Press::write, Press::new, (message, context) -> {
            ServerPlayer player = context.get().getSender();
            context.get().enqueueWork(() -> {
                if (player == null) return;
                if (message.open) open(player, message.pos);
                else happen(player, message.pos);
            });
            context.get().setPacketHandled(true);
        });
        LuckyStats.registerPackets();
    }

    static void show(ServerPlayer player, BlockPos pos) {
        if (TURNING.containsKey(GlobalPos.of(player.level().dimension(), pos))) return;
        RepalamodMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), new Show(pos));
    }

    /** Draws the event. False when the block cannot be opened. */
    public static boolean open(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        GlobalPos key = GlobalPos.of(level.dimension(), pos);
        if (!player.isAlive() || player.isSpectator() || pos.distToCenterSqr(player.position()) > REACH * REACH || !level.isLoaded(pos) || TURNING.containsKey(key)
                || !Profiles.server().is(Toggle.LUCKY_BLOCKS) || !level.mayInteract(player, pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof LuckyBlock block)) return false;
        LuckyEvent event = block.pool().draw(level.random, block.onlyGood());
        Opening opening = new Opening(player.getUUID(), event, block.rewards());
        level.setBlockAndUpdate(pos, state.setValue(LuckyBlock.OPENED, true));
        TURNING.put(key, opening);
        RepalamodMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), new Drawn(pos, block.pool().events().indexOf(event)));
        RepalamodMod.queueServerWork(ROLL_TICKS + SHOWN_TICKS + GRACE, () -> {
            if (TURNING.get(key) != opening) return;
            // gone or in another dimension: the block closes again and can be opened by the next one
            if (!happen(player, pos)) {
                TURNING.remove(key);
                BlockState now = level.getBlockState(pos);
                if (now.getBlock() instanceof LuckyBlock) level.setBlockAndUpdate(pos, now.setValue(LuckyBlock.OPENED, false));
            }
        });
        return true;
    }

    /** The block goes away and its event happens. */
    public static boolean happen(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        GlobalPos key = GlobalPos.of(level.dimension(), pos);
        Opening opening = TURNING.get(key);
        if (opening == null || !opening.player.equals(player.getUUID()) || !player.isAlive() || player.hasDisconnected()) return false;
        TURNING.remove(key);
        level.removeBlock(pos, false);
        run(player, pos, opening.event, opening.rewards);
        LuckyStats.of(level.getServer()).discover(player, opening.event);
        return true;
    }

    /** Also for the lucky sword, which has no block. */
    public static void run(ServerPlayer player, BlockPos pos, LuckyEvent event, ResourceLocation rewards) {
        player.playNotifySound(event.tone() == LuckyEvent.Tone.BAD ? SoundEvents.VILLAGER_NO : SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.0F);
        event.effect().run(new LuckyEffects.Scene(player.serverLevel(), player, pos, rewards));
    }

    static void cancel(ServerLevel level, BlockPos pos) {
        TURNING.remove(GlobalPos.of(level.dimension(), pos));
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        TURNING.clear();
    }
}
