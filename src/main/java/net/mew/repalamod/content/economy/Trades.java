package net.mew.repalamod.content.economy;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.BasicItemListing;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.event.village.WandererTradesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Set;

/**
 * What the villagers do with the things of the mod. They pay a little less than the shop, and sell nothing that the shop
 * takes back: an emerald costs more there than anything they give for it.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Trades {
    private static final int USES = 12;

    private Trades() {}

    @SubscribeEvent
    public static void onVillager(VillagerTradesEvent event) {
        VillagerProfession job = event.getType();
        if (Set.of(VillagerProfession.ARMORER, VillagerProfession.TOOLSMITH, VillagerProfession.WEAPONSMITH).contains(job)) {
            event.getTrades().get(3).add(buys(ModItems.AMETHYST_INGOT.get(), 1, 1, 10));
            event.getTrades().get(4).add(buys(ModItems.TITANE_INGOT.get(), 1, 2, 20));
            event.getTrades().get(5).add(buys(ModItems.PALADIUM_INGOT.get(), 1, 6, 30));
        } else if (job == VillagerProfession.FARMER) {
            event.getTrades().get(2).add(buys(ModItems.EGGPLANT.get(), 16, 1, 10));
            event.getTrades().get(3).add(buys(ModItems.CHERVIL.get(), 10, 1, 15));
            event.getTrades().get(4).add(buys(ModItems.KIWANO.get(), 6, 1, 20));
        } else if (job == VillagerProfession.CLERIC) {
            event.getTrades().get(5).add((trader, random) -> Profiles.server().is(Toggle.CORRUPTION) ? sells(8, ModItems.CORRUPTION_IMMUNITY_POTION.get(), 1, 30).getOffer(trader, random) : null);
        }
    }

    @SubscribeEvent
    public static void onWanderer(WandererTradesEvent event) {
        List<ItemListing> common = event.getGenericTrades(), rare = event.getRareTrades();
        for (var sapling : List.of(ModBlocks.MAPLE_SAPLING, ModBlocks.JACARANDA_SAPLING, ModBlocks.JUDEECERCIS_SAPLING, ModBlocks.OSTRYA_SAPLING, ModBlocks.WATER_BIRCH_SAPLING)) common.add(sells(5, sapling.get(), 1, 1));
        common.add(sells(2, ModBlocks.CLOVER.get(), 2, 1));
        common.add(sells(4, ModBlocks.LUCKY_FLOWER.get(), 1, 1));
        rare.add(sells(12, ModBlocks.PALADIUM_LUCKY_BLOCK.get(), 1, 1));
        rare.add(sells(20, ModItems.TITANE_KEY.get(), 1, 1));
    }

    private static ItemListing buys(ItemLike item, int count, int emeralds, int experience) {
        return new BasicItemListing(new ItemStack(item, count), new ItemStack(Items.EMERALD, emeralds), USES, experience, 0.05F);
    }

    private static ItemListing sells(int emeralds, ItemLike item, int count, int experience) {
        return new BasicItemListing(emeralds, new ItemStack(item, count), 5, experience, 0.05F);
    }
}
