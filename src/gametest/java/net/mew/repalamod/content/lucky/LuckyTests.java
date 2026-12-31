package net.mew.repalamod.content.lucky;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.treasure.Seasons;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@GameTestHolder(RepalamodMod.MODID)
@PrefixGameTestTemplate(false)
public final class LuckyTests {
    private static final BlockPos CENTER = new BlockPos(2, 2, 2);

    /** Every event happens once, high above the other tests, and what it leaves is cleared at once. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void everyEventWorks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevel overworld = level.getServer().overworld();
        long time = overworld.getDayTime();
        BlockPos pos = helper.absolutePos(CENTER).above(140);
        List<String> failed = new ArrayList<>();
        int count = 0;
        for (LuckyPool pool : LuckyPool.values()) {
            Set<String> ids = new HashSet<>();
            for (LuckyEvent event : pool.events()) {
                count++;
                if (!ids.add(event.id())) failed.add(event.id() + " twice");
                if (event.icon() != null && event.iconStack().isEmpty()) failed.add(event.id() + " has no icon");
                for (ItemStack gift : event.gifts()) if (gift.getCount() > gift.getMaxStackSize() && gift.getMaxStackSize() > 1) failed.add(event.id() + " gives too many " + gift);
                ServerPlayer player = player(helper, "Lucky" + count, pos);
                try {
                    event.effect().run(new LuckyEffects.Scene(level, player, pos, RepalamodMod.id("lucky/paladium_lucky_block")));
                } catch (RuntimeException error) {
                    failed.add(event.id() + ": " + error);
                }
                player.discard();
                level.getEntitiesOfClass(Entity.class, new AABB(pos).inflate(60, 60, 60), each -> !(each instanceof Player)).forEach(Entity::discard);
                for (BlockPos at : BlockPos.betweenClosed(pos.offset(-6, -2, -6), pos.offset(6, 9, 6))) if (!level.getBlockState(at).isAir()) level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
                level.getEntitiesOfClass(Entity.class, new AABB(pos).inflate(20), each -> !(each instanceof Player)).forEach(Entity::discard);
            }
        }
        overworld.setDayTime(time);
        overworld.setWeatherParameters(6000, 0, false, false);
        check(failed.isEmpty(), String.join("; ", failed));
        check(count > 400, count + " events");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blockOpensAndGoesWithItsEvent(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(CENTER);
        ServerPlayer player = player(helper, "LuckyOne", pos.above()), other = player(helper, "LuckyTwo", pos.above());
        helper.setBlock(CENTER, ModBlocks.PALADIUM_LUCKY_BLOCK.get());
        check(LuckyOpenings.open(player, pos), "not opened");
        check(helper.getBlockState(CENTER).getValue(LuckyBlock.OPENED), "still closed");
        check(!LuckyOpenings.open(other, pos), "opened twice");
        check(!LuckyOpenings.happen(other, pos), "the event of someone else");
        // broken while it turns: nothing comes back, and the event is gone
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(CENTER), helper.getLevel(), pos, null);
        check(drops.isEmpty(), "gives back " + drops);
        helper.setBlock(CENTER, Blocks.AIR);
        check(!LuckyOpenings.happen(player, pos), "happens without its block");
        helper.setBlock(CENTER, ModBlocks.PALADIUM_LUCKY_BLOCK.get());
        check(Block.getDrops(helper.getBlockState(CENTER), helper.getLevel(), pos, null).get(0).is(ModBlocks.PALADIUM_LUCKY_BLOCK.get().asItem()), "not given back while closed");
        helper.setBlock(CENTER, Blocks.AIR);
        player.discard();
        other.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void endiumOnlyHasGoodEvents(GameTestHelper helper) {
        RandomSource random = RandomSource.create(42);
        int bad = 0;
        for (int i = 0; i < 4000; i++) {
            check(LuckyPool.PALADIUM.draw(random, true).tone() == LuckyEvent.Tone.GOOD, "a bad event");
            if (LuckyPool.PALADIUM.draw(random, false).tone() == LuckyEvent.Tone.BAD) bad++;
        }
        check(bad > 800 && bad < 2800, bad + " bad events of 4000");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void luckyStatsGiveTheirRewardsOnce(GameTestHelper helper) {
        ServerPlayer player = player(helper, "LuckyStats", helper.absolutePos(CENTER));
        LuckyStats stats = new LuckyStats();
        LuckyPool pool = LuckyPool.BLACK;
        check(!stats.claim(player, pool, 0), "given for nothing");
        for (int i = 0; i < 4; i++) stats.discover(player, pool.events().get(i));
        stats.discover(player, pool.events().get(0));
        check(stats.view(player, pool).seen().size() == 4, "seen " + stats.view(player, pool).seen());
        check(stats.claim(player, pool, 0) && !stats.claim(player, pool, 0) && !stats.claim(player, pool, 1), "rewards");
        check(player.getInventory().countItem(ModBlocks.BLACK_LUCKY_BLOCK.get().asItem()) == 5, "no lucky blocks");
        LuckyStats copy = LuckyStats.load(stats.save(new CompoundTag()));
        check(copy.view(player, pool).equals(stats.view(player, pool)), "not saved");
        for (LuckyPool each : LuckyPool.values()) for (int tier = 0; tier < LuckyStats.TIERS; tier++) check(!LuckyStats.rewards(each, tier).isEmpty(), each + " " + tier);
        player.discard();
        helper.succeed();
    }

    /** What comes from the lucky blocks has no recipe, and each of these items does come from somewhere. */
    @GameTest(template = "empty")
    public static void luckyItemsAreNotCrafted(GameTestHelper helper) {
        Set<Item> found = new HashSet<>(), made = new HashSet<>();
        for (LuckyPool pool : LuckyPool.values()) for (LuckyEvent event : pool.events()) event.gifts().forEach(gift -> found.add(gift.getItem()));
        for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) made.add(recipe.getResultItem(helper.getLevel().registryAccess()).getItem());
        List<String> bad = new ArrayList<>();
        for (Item item : List.of(ModItems.LASSO.get(), ModItems.JETPACK.get(), ModItems.LUCKY_SWORD.get(), ModItems.ENDIUM_GAUNTLET.get(), ModItems.GRAPPLE.get(), ModItems.SPACE_BURGER.get(),
                ModItems.CHRISTMAS_STONE.get(), ModItems.HALLOWEEN_STONE.get(), ModItems.RADIO.get(), ModItems.CORRUPTED_SWORD.get(), ModItems.ENDIUM_BATTERY.get(), ModBlocks.SAFE.get().asItem(), ModBlocks.ULTRASAFE.get().asItem(),
                ModBlocks.KAWAII_TNT.get().asItem(), ModItems.CHUNK_ANALYSER.get(), ModItems.WEIGHTED_BOOTS.get(), ModItems.MAGIC_POTION.get(), ModItems.LUCKY_BEANS.get())) {
            if (made.contains(item)) bad.add(item + " is crafted");
            if (!found.contains(item)) bad.add(item + " is in no event");
        }
        for (Block block : ForgeRegistries.BLOCKS) {
            if (block instanceof LuckyBlock && block != ModBlocks.LEGACY_PALADIUM_LUCKY_BLOCK.get() && made.contains(block.asItem())) bad.add(block + " is crafted");
        }
        check(bad.isEmpty(), String.join(", ", bad));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shopSellsTheBlocksOfTheSeason(GameTestHelper helper) {
        LocalDate july = LocalDate.of(2027, 7, 14), friday = LocalDate.of(2027, 11, 26);
        check(Seasons.sold(ModBlocks.JULY_LUCKY_BLOCK.get().asItem(), july) && !Seasons.sold(ModBlocks.JULY_LUCKY_BLOCK.get().asItem(), friday), "july");
        check(Seasons.sold(ModBlocks.BLACK_LUCKY_BLOCK.get().asItem(), friday) && !Seasons.sold(ModBlocks.BLACK_LUCKY_BLOCK.get().asItem(), july), "black");
        check(Seasons.sold(ModBlocks.FINDIUM_LUCKY_BLOCK.get().asItem(), july), "findium");
        helper.succeed();
    }

    private static ServerPlayer player(GameTestHelper helper, String name, BlockPos at) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
        player.getInventory().clearContent();
        player.setHealth(player.getMaxHealth());
        player.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
        return player;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
