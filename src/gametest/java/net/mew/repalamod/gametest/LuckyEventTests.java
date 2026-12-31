package net.mew.repalamod.gametest;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.lucky.LuckyEffects;
import net.mew.repalamod.content.lucky.LuckyEvent;
import net.mew.repalamod.content.lucky.LuckyPool;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

@GameTestHolder(RepalamodMod.MODID)
@PrefixGameTestTemplate(false)
public class LuckyEventTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);
    /** Those that shake the world around the other tests. */
    private static final List<String> LEFT_OUT = List.of("allumer_le_feu", "armaguedon", "badaboum", "boom", "big_boom", "megaboom", "expala_osion", "piggy_rodeo", "whiter_enerve", "ghast_dans_l_ame", "spam_tp", "geyser",
            "carte_au_tresor", "labyrinthe", "ca_fait_haut", "hasta_la_vista", "reflexe", "la_haut", "silence_ca_tourne", "t_ki");

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void eventsOfTheMainPoolsRun(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        BlockPos high = helper.absolutePos(CENTER).above(60);
        for (LuckyPool pool : List.of(LuckyPool.PALADIUM, LuckyPool.FINDIUM)) for (LuckyEvent event : pool.events()) {
            if (LEFT_OUT.contains(event.id()) || pool == LuckyPool.FINDIUM && !List.of("explosif", "not_found", "bien_mais_pas_trop", "bou_bam", "coordonnees_de_fuze", "creepesque", "declassement", "end", "faux_billets", "inventaire_plein",
                    "invocateur", "melange_de_grand_mere", "ne_bois_pas_ca", "ouaiche_t_es_tres_relou", "pas_la", "villa_nul").contains(event.id())) continue;
            player.setPos(high.getCenter());
            try {
                event.effect().run(new LuckyEffects.Scene(helper.getLevel(), player, high, RepalamodMod.id("lucky/paladium")));
            } catch (RuntimeException wrong) {
                throw new GameTestAssertException(event.id() + ": " + wrong);
            }
            if (event.id().equals("pssssssss")) {
                List<Creeper> creepers = helper.getLevel().getEntitiesOfClass(Creeper.class, new AABB(high).inflate(8));
                check(creepers.size() == 10 && creepers.stream().allMatch(Creeper::isPowered), creepers.size() + " powered creepers");
            }
            helper.getLevel().getEntitiesOfClass(Entity.class, new AABB(high).inflate(24), each -> each != player && !(each instanceof ServerPlayer)).forEach(Entity::discard);
            BlockPos.betweenClosed(high.offset(-12, -12, -12), high.offset(12, 62, 12)).forEach(at -> {
                if (!helper.getLevel().getBlockState(at).isAir()) helper.getLevel().setBlock(at, Blocks.AIR.defaultBlockState(), 2);
            });
            player.getInventory().clearContent();
        }
        check(player.hasEffect(ModEffects.UPSIDE_DOWN.get()) && player.hasEffect(ModEffects.INVERSION.get()) && player.hasEffect(ModEffects.BUNNY.get()), "effects");
        player.removeAllEffects();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theFakeBlockRunsAway(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        BlockPos pos = helper.absolutePos(CENTER);
        BlockState fake = ModBlocks.FAKE_PALADIUM_BLOCK.get().defaultBlockState();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        helper.getLevel().setBlockAndUpdate(pos, fake);
        check(!fake.onDestroyedByPlayer(helper.getLevel(), pos, player, true, fake.getFluidState()), "broken at once");
        BlockPos found = BlockPos.betweenClosedStream(pos.offset(-21, -24, -21), pos.offset(21, 42, 21)).filter(at -> helper.getLevel().getBlockState(at).is(fake.getBlock())).map(BlockPos::immutable).findFirst().orElse(null);
        check(found != null && !found.equals(pos) && helper.getLevel().getBlockState(found).getValue(BlockStateProperties.AGE_15) == 1, "not elsewhere: " + found);
        player.getMainHandItem().enchant(Enchantments.SILK_TOUCH, 1);
        check(helper.getLevel().getBlockState(found).onDestroyedByPlayer(helper.getLevel(), found, player, true, fake.getFluidState()) && helper.getLevel().getBlockState(found).isAir(), "silk touch does not stop it");
        helper.succeed();
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "lucky"));
        player.gameMode.changeGameModeForPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(helper.absolutePos(CENTER).getCenter());
        return player;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
