package net.mew.repalamod.content;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.ForgeMod;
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
            "endium_tank", ModBlocks.PALADIUM_TANK, "pave", () -> Blocks.COBBLESTONE, "outpost_totem", () -> Blocks.CHISELED_STONE_BRICKS);

    private static final Map<String, Supplier<Item>> ITEMS = Map.of("parchment", () -> Items.PAPER, "scroll", () -> Items.PAPER, "amethyst_dynamite", ModItems.DYNAMITE, "titane_dynamite", ModItems.DYNAMITE, "paladium_dynamite", ModItems.DYNAMITE,
            "endium_spear", ModItems.ENDIUM_SWORD, "endium_stick", ModItems.IRON_STICK, "green_paladium_stick", ModItems.IRON_STICK, "golem_spawner", ModItems.GUARDIAN_STONE, "voragos_key", ModItems.MANELIOS_KEY);

    private RemovedContent() {}

    @SubscribeEvent
    public static void onMissing(MissingMappingsEvent event) {
        for (var missing : event.getMappings(ForgeRegistries.Keys.BLOCKS, RepalamodMod.MODID)) {
            Supplier<Block> now = BLOCKS.get(missing.getKey().getPath());
            if (now != null) missing.remap(now.get());
        }
        for (var missing : event.getMappings(ForgeRegistries.Keys.ENTITY_TYPES, RepalamodMod.MODID)) if (missing.getKey().getPath().equals("voragos")) missing.ignore();
        for (var missing : event.getMappings(ForgeRegistries.Keys.FLUIDS, RepalamodMod.MODID)) if (missing.getKey().getPath().equals("water_birch_sap")) missing.remap(Fluids.WATER);
        for (var missing : event.getMappings(ForgeRegistries.Keys.FLUID_TYPES, RepalamodMod.MODID)) if (missing.getKey().getPath().equals("water_birch_sap")) missing.remap(ForgeMod.WATER_TYPE.get());
        for (var missing : event.getMappings(ForgeRegistries.Keys.ITEMS, RepalamodMod.MODID)) {
            Supplier<Block> now = BLOCKS.get(missing.getKey().getPath());
            if (now != null) missing.remap(now.get().asItem());
            else if (ITEMS.containsKey(missing.getKey().getPath())) missing.remap(ITEMS.get(missing.getKey().getPath()).get());
            // the heads of amethyst and titane were only a step on the way to the tool
            else if (missing.getKey().getPath().endsWith("_head")) missing.remap(ForgeRegistries.ITEMS.getValue(RepalamodMod.id(missing.getKey().getPath().replace("_hoe_head", "_radius_hoe").replace("_head", ""))));
        }
    }
}
