package net.mew.repalamod.compat;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.tool.HammerMiningZone;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The ores of Paladium are mined one by one: the mods that take a whole vein get only the one the player aimed at. The
 * hammers of the mod keep their area.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class VeinMining {
    /** After this many ticks, what the player had hit does not say anything any more. */
    private static final int RECENT = 200;
    private static final Map<ServerPlayer, Mining> MINING = new WeakHashMap<>();

    private static final class Mining {
        private BlockPos hit;
        private int hitAt = -RECENT, brokeAt = -1;
    }

    private VeinMining() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHit(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Mining mining = MINING.computeIfAbsent(player, key -> new Mining());
        mining.hit = event.getPos().immutable();
        mining.hitAt = player.server.getTickCount();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !isOurs(event.getState()) || HammerMiningZone.isBreaking() || !Profiles.server().is(Toggle.MINI_MOD_COMPAT)) return;
        Mining mining = MINING.computeIfAbsent(player, key -> new Mining());
        int now = player.server.getTickCount();
        boolean aimed = event.getPos().equals(mining.hit);
        boolean stillAiming = mining.hit != null && now - mining.hitAt < RECENT && isOurs(event.getLevel().getBlockState(mining.hit));
        if (!aimed && (mining.brokeAt == now || stillAiming)) event.setCanceled(true);
        else mining.brokeAt = now;
    }

    public static boolean isOurs(BlockState state) {
        return state.is(Tags.Blocks.ORES) && RepalamodMod.MODID.equals(ForgeRegistries.BLOCKS.getKey(state.getBlock()).getNamespace());
    }
}
