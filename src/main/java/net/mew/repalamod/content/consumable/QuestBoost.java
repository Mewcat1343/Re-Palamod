package net.mew.repalamod.content.consumable;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** The quest potion: each step of a contract or of a quest counts twice for a while. Lost on death, like a potion. */
public final class QuestBoost {
    private static final String UNTIL = "repalamod_quest_until";
    private static final int MINUTES = 10;

    private QuestBoost() {}

    public static void give(ServerPlayer player) {
        player.getPersistentData().putLong(UNTIL, player.level().getGameTime() + MINUTES * 1200L);
        player.displayClientMessage(Component.translatable("message.repalamod.quest_boost", MINUTES), true);
    }

    public static boolean on(ServerPlayer player) {
        return player.level().getGameTime() < player.getPersistentData().getLong(UNTIL);
    }
}
