package net.mew.repalamod.content.job;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.boss.GuardianBossEntity;
import net.mew.repalamod.content.contract.Contract;
import net.mew.repalamod.content.contract.Contracts;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.brewing.PlayerBrewedPotionEvent;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.LinkedHashMap;
import java.util.Map;

/** What each job is paid for, and what its level brings. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class JobEvents {
    private static final String FROM_SPAWNER = "repalamod_spawner", PAID = "repalamod_job_paid";
    private static final double SPAWNER_SHARE = 0.25D, BOSS_EXPERIENCE = 400.0D;
    private static final Map<TagKey<Block>, Integer> ORES = new LinkedHashMap<>();

    static {
        for (var entry : new Object[][] {{"endium", 60}, {"green_paladium", 35}, {"paladium", 25}, {"findium", 20}, {"trixium", 20}, {"invoker", 20}, {"titane", 12}, {"amethyst", 7}, {"xp", 5}}) {
            ORES.put(BlockTags.create(new net.minecraft.resources.ResourceLocation("forge", "ores/" + entry[0])), (Integer) entry[1]);
        }
        ORES.put(Tags.Blocks.ORES_NETHERITE_SCRAP, 40);
        ORES.put(BlockTags.EMERALD_ORES, 15);
        ORES.put(BlockTags.DIAMOND_ORES, 15);
        ORES.put(BlockTags.GOLD_ORES, 5);
        ORES.put(BlockTags.LAPIS_ORES, 5);
        ORES.put(Tags.Blocks.ORES, 2);
    }

    private JobEvents() {}

    public static int oreExperience(BlockState state) {
        for (var entry : ORES.entrySet()) {
            if (state.is(entry.getKey())) return entry.getValue();
        }
        return 0;
    }

    public static boolean ripe(BlockState state) {
        return state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state) || state.getBlock() instanceof NetherWartBlock && state.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE
                || state.getBlock() instanceof CocoaBlock && state.getValue(CocoaBlock.AGE) == CocoaBlock.MAX_AGE;
    }

    /** An ore taken with silk touch pays nothing: it can be placed again. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.isCreative() || !(event.getLevel() instanceof ServerLevel level)) return;
        BlockState state = event.getState();
        int ore = oreExperience(state);
        Job job = ore > 0 ? Job.MINER : ripe(state) ? Job.FARMER : null;
        if (job == null || !player.hasCorrectToolForDrops(state)) return;
        ItemStack tool = player.getMainHandItem();
        if (job == Job.MINER && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) > 0) return;
        Contracts.count(player, job == Job.MINER ? state : Contract.CROPS);
        Jobs.work(player, job, job == Job.MINER ? ore : state.getBlock().getDescriptionId().startsWith("block.repalamod.") ? 5 : 2);
        if (player.getRandom().nextInt(100) >= Jobs.bonus(player, job)) return;
        BlockPos pos = event.getPos();
        for (ItemStack drop : Block.getDrops(state, level, pos, null, player, tool)) Block.popResource(level, pos, drop);
    }

    @SubscribeEvent
    public static void onBirth(BabyEntitySpawnEvent event) {
        if (!(event.getCausedByPlayer() instanceof ServerPlayer player)) return;
        Contracts.count(player, Contract.BREEDING);
        Jobs.work(player, Job.FARMER, 8);
    }

    @SubscribeEvent
    public static void onSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getSpawnType() == MobSpawnType.SPAWNER) event.getEntity().getPersistentData().putBoolean(FROM_SPAWNER, true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead instanceof Mob) || !(dead instanceof Enemy) || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        Contracts.count(player, dead.getType());
        double pay = dead.getType().is(Tags.EntityTypes.BOSSES) ? BOSS_EXPERIENCE : Math.min(60.0D, dead.getMaxHealth() / 3.0D);
        Jobs.work(player, Job.HUNTER, dead.getPersistentData().getBoolean(FROM_SPAWNER) || GuardianBossEntity.isHelper(dead) ? pay * SPAWNER_SHARE : pay);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof Enemy && event.getSource().getEntity() instanceof ServerPlayer player) event.setAmount(event.getAmount() * (1.0F + Jobs.bonus(player, Job.HUNTER) / 100.0F));
    }

    /** The stack taken out of the stand is marked: put back and taken again, it pays only once. */
    @SubscribeEvent
    public static void onBrewed(PlayerBrewedPotionEvent event) {
        ItemStack stack = event.getStack();
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Potion potion = PotionUtils.getPotion(stack);
        if (potion.getEffects().isEmpty() || stack.getOrCreateTag().getBoolean(PAID)) return;
        stack.getOrCreateTag().putBoolean(PAID, true);
        Contracts.count(player, Contract.POTIONS);
        Jobs.work(player, Job.ALCHEMIST, 12);
    }

    /** The effect is given again, longer: the game keeps the longest. */
    @SubscribeEvent
    public static void onDrunk(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getItem().getItem() instanceof PotionItem)) return;
        int bonus = Jobs.bonus(player, Job.ALCHEMIST);
        if (bonus == 0) return;
        for (MobEffectInstance effect : PotionUtils.getMobEffects(event.getItem())) {
            if (effect.getEffect().isInstantenous() || !effect.getEffect().isBeneficial()) continue;
            player.addEffect(new MobEffectInstance(effect.getEffect(), effect.getDuration() * (100 + bonus) / 100, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
        }
    }
}
