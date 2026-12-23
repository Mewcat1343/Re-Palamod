package net.mew.repalamod.procedures;

import net.mew.repalamod.init.RepalamodModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "repalamod")
public final class AngelicWaterHealing {
    private static final float HEAL = 2.0F;
    private static final int INTERVAL = 20;

    private AngelicWaterHealing() {}

    private static boolean inAngelic(Level level, BlockPos pos) {
        return level.getFluidState(pos).getType().isSame(RepalamodModFluids.ANGELIC_WATER.get());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % INTERVAL != 0 || player.getHealth() >= player.getMaxHealth()) return;
        Level level = player.level();
        if (inAngelic(level, player.blockPosition()) || inAngelic(level, BlockPos.containing(player.getEyePosition()))) {
            player.heal(HEAL);
        }
    }
}