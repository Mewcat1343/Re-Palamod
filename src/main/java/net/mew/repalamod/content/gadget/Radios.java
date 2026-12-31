package net.mew.repalamod.content.gadget;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModEffects;
import net.mew.repalamod.registry.ModItems;
import net.mew.repalamod.registry.ModSounds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;
import java.util.function.Supplier;

/** The three radios play the songs of FuzeIII, by chance or by choice. */
public final class Radios {
    /** {@code title} is a key of the language files. */
    public record Song(Supplier<SoundEvent> sound, String title) {}

    public static final List<Song> SONGS = List.of(song(ModSounds.ON_M_APPELLE_FUZEIII, "fuzeiii_disc"), song(ModSounds.FUZE_REINE_DES_NEIGES, "fuze_reine_des_neiges_disc"),
            song(ModSounds.KUMIZ, "kumiz_disc"), song(ModSounds.NATIONS_GLORY, "nations_glory_disc"), song(ModSounds.MII_CHALLENGE, "mii_challenge_disc"),
            song(ModSounds.ROULETTE_PALADIUM, "roulette_paladium_disc"), song(ModSounds.PALADIUM_GO, "paladium_go_disc"),
            song(ModSounds.PALADIUM_BEST_SONG, "paladium_best_song_disc"), song(ModSounds.REFUZAY, "refuzay_disc"));
    private static final double PARALYSIS_RANGE = 10.0D;
    private static final int PARALYSIS_TICKS = 5 * 60 * 20;
    private static final float NEAR = 2.0F, FAR = 8.0F;

    /** Opens the screen of the administrators. */
    public record Open() {}

    /** The song chosen there, or -1 for silence. */
    public record Play(int song) {
        Play(FriendlyByteBuf buffer) {
            this(buffer.readVarInt());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(song);
        }
    }

    public static Runnable onOpen = () -> {};

    private Radios() {}

    private static Song song(Supplier<SoundEvent> sound, String disc) {
        return new Song(sound, "item.repalamod." + disc + ".desc");
    }

    public static void registerPackets() {
        RepalamodMod.addNetworkMessage(Open.class, (message, buffer) -> {}, buffer -> new Open(), (message, context) -> {
            if (context.get().getDirection().getReceptionSide().isClient()) context.get().enqueueWork(() -> onOpen.run());
            context.get().setPacketHandled(true);
        });
        RepalamodMod.addNetworkMessage(Play.class, Play::write, Play::new, (message, context) -> {
            ServerPlayer player = context.get().getSender();
            context.get().enqueueWork(() -> {
                if (player == null || !administers(player) || !player.isHolding(ModItems.ADMIN_RADIO.get())) return;
                if (message.song < 0) stop(player, FAR);
                else play(player, message.song, FAR);
            });
            context.get().setPacketHandled(true);
        });
    }

    private static boolean administers(ServerPlayer player) {
        return player.isCreative() || player.hasPermissions(2);
    }

    /** Several radios at once would only make noise: the last one wins. */
    private static void stop(ServerPlayer player, float volume) {
        for (ServerPlayer near : player.serverLevel().players()) {
            if (near.distanceTo(player) > 16.0F * volume) continue;
            for (Song song : SONGS) near.connection.send(new ClientboundStopSoundPacket(song.sound.get().getLocation(), SoundSource.RECORDS));
        }
    }

    private static void play(ServerPlayer player, int index, float volume) {
        if (index >= SONGS.size()) return;
        Song song = SONGS.get(index);
        stop(player, volume);
        player.level().playSound(null, player, song.sound.get(), SoundSource.RECORDS, volume, 1.0F);
        Component title = Component.translatable("record.nowPlaying", Component.translatable(song.title));
        for (ServerPlayer near : player.serverLevel().players()) if (near.distanceTo(player) <= 16.0F * volume) near.displayClientMessage(title, true);
    }

    public static boolean listen(ServerPlayer player, ItemStack stack) {
        play(player, player.getRandom().nextInt(SONGS.size()), NEAR);
        return true;
    }

    /** Whoever is close stays there and listens. */
    public static boolean paralyse(ServerPlayer player, ItemStack stack) {
        for (LivingEntity target : FieldGadgets.targets(player, PARALYSIS_RANGE, target -> true)) target.addEffect(new MobEffectInstance(ModEffects.PARALYSIS.get(), PARALYSIS_TICKS), player);
        return listen(player, stack);
    }

    public static boolean choose(ServerPlayer player, ItemStack stack) {
        if (!administers(player)) {
            player.displayClientMessage(Component.translatable("message.repalamod.admin_radio"), true);
            return false;
        }
        RepalamodMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), new Open());
        return true;
    }
}
