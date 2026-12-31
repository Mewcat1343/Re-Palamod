package net.mew.repalamod.content.fluid;

import net.mew.repalamod.registry.ModEffects;
import net.mew.repalamod.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "repalamod")
public final class SulfuricWaterDamage {
    private static final float DAMAGE = 2.80F;
    private static final int INTERVAL = 10;

    private SulfuricWaterDamage() {}

    private static boolean inSulfuric(Level level, BlockPos pos) {
        return level.getFluidState(pos).getType().isSame(ModFluids.SULFURIC_WATER.get());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % INTERVAL != 0 || player.hasEffect(ModEffects.SULFURIC_PROTECTION.get())) return;
        Level level = player.level();
        if (inSulfuric(level, player.blockPosition()) || inSulfuric(level, BlockPos.containing(player.getEyePosition()))) {
            player.hurt(level.damageSources().magic(), DAMAGE);
        }
    }
}
