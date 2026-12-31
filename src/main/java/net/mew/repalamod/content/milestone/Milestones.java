package net.mew.repalamod.content.milestone;

import net.mew.repalamod.RepalamodMod;
import net.minecraft.advancements.Advancement;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;

/** Advancements that no trigger of the game can see. Their files ask for something impossible; the code grants them. */
public final class Milestones {
    private Milestones() {}

    public static void reach(ServerPlayer player, String advancement) {
        if (player instanceof FakePlayer) return;
        Advancement found = player.server.getAdvancements().getAdvancement(RepalamodMod.id(advancement));
        if (found == null) return;
        for (String left : player.getAdvancements().getOrStartProgress(found).getRemainingCriteria()) player.getAdvancements().award(found, left);
    }
}
