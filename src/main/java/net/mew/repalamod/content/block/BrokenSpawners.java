package net.mew.repalamod.content.block;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.TierSortingRegistry;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The cage of a dungeon spawner can be kept with a pickaxe better than iron. It takes the place of the nether star in our spawners. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class BrokenSpawners {
    private BrokenSpawners() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (!event.getState().is(Blocks.SPAWNER) || player.isCreative() || !(event.getLevel() instanceof ServerLevel level) || !(player.getMainHandItem().getItem() instanceof PickaxeItem pickaxe)) return;
        if (!TierSortingRegistry.getTiersLowerThan(pickaxe.getTier()).contains(Tiers.IRON)) return;
        Block.popResource(level, event.getPos(), new ItemStack(ModBlocks.BROKEN_SPAWNER.get()));
    }
}
