package net.mew.repalamod.content.lucky;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

/** The lucky drawers have no reels: breaking one gives a surprise from the table "repalamod:lucky/(tier)" or, with some bad luck, trouble. */
public class LuckyDrawerBlock extends Block {
    private final String tier;
    private final int badLuckPercent;

    public LuckyDrawerBlock(Properties properties, String tier, int badLuckPercent) {
        super(properties);
        this.tier = tier;
        this.badLuckPercent = badLuckPercent;
    }

    public ResourceLocation rewards() {
        return RepalamodMod.id("lucky/" + tier);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, ItemStack tool) {
        if (!(level instanceof ServerLevel server) || !Profiles.server().is(Toggle.LUCKY_BLOCKS)) {
            super.playerDestroy(level, player, pos, state, blockEntity, tool);
            return;
        }
        player.awardStat(Stats.BLOCK_MINED.get(this));
        player.causeFoodExhaustion(0.005F);
        if (server.random.nextInt(100) < badLuckPercent) trouble(server, player, pos);
        else reward(server, player, pos, rewards());
    }

    public static void reward(ServerLevel level, Player player, BlockPos pos, ResourceLocation rewards) {
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withLuck(player.getLuck()).create(LootContextParamSets.CHEST);
        // what the world does not have is taken out of the draw: it may leave nothing
        for (int tries = 0; tries < 20; tries++) {
            var gifts = level.getServer().getLootData().getLootTable(rewards).getRandomItems(params);
            gifts.forEach(stack -> popResource(level, pos, stack));
            if (!gifts.isEmpty()) return;
        }
    }

    private static void trouble(ServerLevel level, Player player, BlockPos pos) {
        RandomSource random = level.random;
        switch (random.nextInt(5)) {
            case 0 -> {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt == null) return;
                bolt.moveTo(Vec3.atBottomCenterOf(pos));
                level.addFreshEntity(bolt);
            }
            case 1 -> EntityType.TNT.spawn(level, pos, MobSpawnType.TRIGGERED);
            case 2 -> {
                for (int i = 0; i < 3; i++) EntityType.ZOMBIE.spawn(level, pos, MobSpawnType.TRIGGERED);
            }
            case 3 -> EntityType.WITCH.spawn(level, pos, MobSpawnType.TRIGGERED);
            default -> {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100));
                player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 60));
            }
        }
    }
}
