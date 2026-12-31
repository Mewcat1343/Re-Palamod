package net.mew.repalamod.content;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;

import java.util.Map;
import java.util.function.Supplier;

/** What became of the blocks that Paladium never had, in the worlds made before 0.21. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class RemovedContent {
    private static final Map<String, Supplier<Block>> BLOCKS = Map.of("diamond_tank", ModBlocks.AMETHYST_TANK, "emerald_tank", ModBlocks.GOLDEN_TANK, "green_paladium_tank", ModBlocks.PALADIUM_TANK,
            "endium_tank", ModBlocks.PALADIUM_TANK, "pave", () -> Blocks.COBBLESTONE);

    private RemovedContent() {}

    @SubscribeEvent
    public static void onMissing(MissingMappingsEvent event) {
        for (var missing : event.getMappings(ForgeRegistries.Keys.BLOCKS, RepalamodMod.MODID)) {
            Supplier<Block> now = BLOCKS.get(missing.getKey().getPath());
            if (now != null) missing.remap(now.get());
        }
        for (var missing : event.getMappings(ForgeRegistries.Keys.ITEMS, RepalamodMod.MODID)) {
            Supplier<Block> now = BLOCKS.get(missing.getKey().getPath());
            if (now != null) missing.remap(now.get().asItem());
            else if (missing.getKey().getPath().equals("endium_spear")) missing.remap(ModItems.ENDIUM_SWORD.get());
        }
    }
}
