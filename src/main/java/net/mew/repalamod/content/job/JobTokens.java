package net.mew.repalamod.content.job;

import net.mew.repalamod.content.OptionalContent;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.expedition.Rarity;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Every three to five levels of a job, a token: its owner picks one card out of three, and the higher the level, the
 * better the cards. What they hold follows from the token alone, so the client finds the same as the server.
 */
public final class JobTokens {
    public enum Card { MONEY, EXPERIENCE, ITEM }

    /** {@code seed} is drawn with the token: coming back later changes nothing to its cards. */
    public record Token(Job job, int level, int seed) {
        Token(FriendlyByteBuf buffer) {
            this(buffer.readEnum(Job.class), buffer.readVarInt(), buffer.readInt());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeEnum(job).writeVarInt(level).writeInt(seed);
        }

        public Rarity rarity() {
            return Rarity.values()[Math.min(Rarity.values().length - 1, (Job.step(level) - 1) / 5)];
        }

        private RandomSource random(Card card) {
            return RandomSource.create(seed * 31L + card.ordinal());
        }

        /** About half of what the last step of the job paid. */
        public long money() {
            double pay = JobTable.money(Job.levelOfStep(Job.step(level))) * (0.4D + 0.2D * random(Card.MONEY).nextDouble());
            return Math.max(500, Math.round(pay / 100) * 100);
        }

        /** Between a third and two thirds of the level in progress. Nothing at the last one. */
        public int experience() {
            int next = Job.total(level + 1) - Job.total(level);
            return (int) Math.round(next * (0.35D + 0.3D * random(Card.EXPERIENCE).nextDouble()));
        }

        /** One of the gifts of the last steps. */
        public ItemStack item() {
            List<ItemStack> found = new ArrayList<>();
            int step = Job.step(level);
            for (int i = Math.max(1, step - 4); i <= step; i++) for (ItemStack gift : JobTable.gifts(job, Job.levelOfStep(i))) {
                if (!gift.is(ModItems.PALADIUM_INGOT.get()) && !gift.is(ModItems.LEGENDARY_STONE_RANDOM.get()) && OptionalContent.allows(Profiles.current(), gift.getItem())) found.add(gift);
            }
            return found.isEmpty() ? new ItemStack(ModItems.PALADIUM_INGOT.get(), 2 + step) : found.get(random(Card.ITEM).nextInt(found.size()));
        }

        public boolean has(Card card) {
            return switch (card) {
                case MONEY -> Profiles.current().is(Toggle.ECONOMY);
                case EXPERIENCE -> experience() > 0;
                case ITEM -> true;
            };
        }
    }

    private static final int SOONEST = 3, LATEST = 5;
    private static final String TOKENS = "tokens", NEXT = "next_";

    private JobTokens() {}

    private static int gap(ServerPlayer player) {
        return SOONEST + player.getRandom().nextInt(LATEST - SOONEST + 1);
    }

    static List<Token> read(CompoundTag data) {
        int[] saved = data.getIntArray(TOKENS);
        List<Token> tokens = new ArrayList<>();
        for (int i = 0; i + 2 < saved.length; i += 3) tokens.add(new Token(Job.values()[saved[i]], saved[i + 1], saved[i + 2]));
        return tokens;
    }

    private static void write(CompoundTag data, List<Token> tokens) {
        data.putIntArray(TOKENS, tokens.stream().flatMapToInt(token -> Arrays.stream(new int[] {token.job.ordinal(), token.level, token.seed})).toArray());
    }

    /** At each new level. The count starts again from each token, and losing levels gives none twice. */
    static void levelUp(ServerPlayer player, Job job, int level) {
        if (!Profiles.server().is(Toggle.JOB_TOKENS)) return;
        Jobs.change(player, data -> {
            int next = data.getInt(NEXT + job.id());
            if (next == 0) next = level - 1 + gap(player);
            if (level >= next) {
                List<Token> tokens = read(data);
                tokens.add(new Token(job, level, player.getRandom().nextInt()));
                write(data, tokens);
                next = level + gap(player);
                player.sendSystemMessage(Component.translatable("message.repalamod.job.token", Component.translatable("job.repalamod." + job.id()).withStyle(style -> style.withColor(job.color & 0xFFFFFF))));
            }
            data.putInt(NEXT + job.id(), next);
        });
    }

    /** The token is known by its seed: a second click on a card that is gone gives nothing. */
    public static void spend(ServerPlayer player, int seed, int card) {
        if (card < 0 || card >= Card.values().length || !Profiles.server().is(Toggle.JOB_TOKENS)) return;
        Card chosen = Card.values()[card];
        Token token = Jobs.tokens(player).stream().filter(each -> each.seed == seed).findFirst().orElse(null);
        if (token == null || !token.has(chosen)) return;
        Jobs.change(player, data -> {
            List<Token> left = read(data);
            left.remove(token);
            write(data, left);
        });
        switch (chosen) {
            case MONEY -> Economy.reward(player, token.money());
            case EXPERIENCE -> Jobs.give(player, token.job, token.experience());
            case ITEM -> {
                ItemStack gift = token.item();
                if (!player.getInventory().add(gift)) player.drop(gift, false);
            }
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
        Jobs.sync(player);
    }
}
