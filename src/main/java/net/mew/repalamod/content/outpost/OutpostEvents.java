package net.mew.repalamod.content.outpost;

import net.mew.repalamod.RepalamodMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** An outpost is fought for, not walled up: nobody builds, digs or blows up anything around its totem. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class OutpostEvents {
    private static final int PROTECTED = 12;

    private OutpostEvents() {}

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (stop(event.getPlayer(), event.getLevel(), event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (stop(event.getEntity(), event.getLevel(), event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks().removeIf(pos -> OutpostTotemEntity.near(event.getLevel(), pos, PROTECTED));
    }

    private static boolean stop(Entity entity, LevelAccessor accessor, BlockPos pos) {
        if (!(accessor instanceof Level level) || level.isClientSide || !OutpostTotemEntity.near(level, pos, PROTECTED)) return false;
        if (entity instanceof Player player) {
            if (player.isCreative()) return false;
            player.displayClientMessage(Component.translatable("outpost.repalamod.protected").withStyle(ChatFormatting.RED), true);
        }
        return true;
    }
}
