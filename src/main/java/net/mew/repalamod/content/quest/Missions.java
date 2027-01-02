package net.mew.repalamod.content.quest;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.consumable.QuestBoost;
import net.mew.repalamod.content.faction.FactionQuests;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Moves the quests of the day and those of the faction forward with what a player does. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Missions {
    private Missions() {}

    /** {@code what}: the block broken, the type of the creature killed, or the mission itself for the other actions. */
    public static void count(ServerPlayer player, Object what) {
        if (player.isCreative()) return;
        for (int times = QuestBoost.on(player) ? 2 : 1; times > 0; times--) {
            Quests.count(player, what);
            FactionQuests.count(player, what);
        }
    }

    @SubscribeEvent
    public static void onFished(ItemFishedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) count(player, Mission.FISHING);
    }
}
