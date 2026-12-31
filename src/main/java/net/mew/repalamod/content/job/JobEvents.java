package net.mew.repalamod.content.job;

import org.jetbrains.annotations.Nullable;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.boss.GuardianBossEntity;
import net.mew.repalamod.content.contract.Contract;
import net.mew.repalamod.content.contract.Contracts;
import net.mew.repalamod.content.job.JobSources.Way;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;


/** What each job is paid for, and what its level brings. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class JobEvents {
    private static final String FROM_SPAWNER = "repalamod_spawner", PAID = "repalamod_job_paid";
    private static final double SPAWNER_SHARE = 0.25D, OTHER_ORES = 9.0D;
    private JobEvents() {}

    public static boolean ripe(BlockState state) {
        return state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state) || state.getBlock() instanceof NetherWartBlock && state.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE
                || state.getBlock() instanceof CocoaBlock && state.getValue(CocoaBlock.AGE) == CocoaBlock.MAX_AGE;
    }

    /** Fruits still on their stem and canes that stand on another one: what a player puts down pays nothing. */
    private static boolean grown(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.is(Blocks.SUGAR_CANE)) return level.getBlockState(pos.below()).is(Blocks.SUGAR_CANE);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState stem = level.getBlockState(pos.relative(side));
            if (stem.getBlock() instanceof AttachedStemBlock && stem.getValue(AttachedStemBlock.FACING) == side.getOpposite()) return true;
        }
        return false;
    }

    public static void pay(ServerPlayer player, @Nullable JobSources.Source source, double times) {
        if (source != null) Jobs.work(player, source.job(), source.pays(Jobs.level(player, source.job())) * times);
    }

    /** An ore taken with silk touch pays nothing: it can be placed again. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.isCreative() || !(event.getLevel() instanceof ServerLevel level)) return;
        BlockState state = event.getState();
        JobSources.Source source = JobSources.block(state);
        boolean ore = state.is(Tags.Blocks.ORES);
        if (source == null && !ore || !player.hasCorrectToolForDrops(state)) return;
        Job job = source == null ? Job.MINER : source.job();
        if (job == Job.FARMER && !ripe(state) && !grown(level, event.getPos(), state)) return;
        ItemStack tool = player.getMainHandItem();
        if (ore && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) > 0) return;
        if (ore || ripe(state)) Contracts.count(player, ore ? state : Contract.CROPS);
        // the ores of other mods pay a little too
        if (source == null) Jobs.work(player, job, OTHER_ORES);
        else pay(player, source, 1);
        if (!ore && !ripe(state)) return;
        if (player.getRandom().nextInt(100) >= Jobs.bonus(player, job)) return;
        BlockPos pos = event.getPos();
        for (ItemStack drop : Block.getDrops(state, level, pos, null, player, tool)) Block.popResource(level, pos, drop);
    }

    @SubscribeEvent
    public static void onBirth(BabyEntitySpawnEvent event) {
        if (!(event.getCausedByPlayer() instanceof ServerPlayer player)) return;
        Contracts.count(player, Contract.BREEDING);
        pay(player, JobSources.find(Way.BREED, null), 1);
    }

    @SubscribeEvent
    public static void onSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getSpawnType() == MobSpawnType.SPAWNER) event.getEntity().getPersistentData().putBoolean(FROM_SPAWNER, true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead instanceof Mob mob) || dead.isBaby() && !(dead instanceof Enemy) || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (dead instanceof Enemy) Contracts.count(player, dead.getType());
        double share = mob.getPersistentData().getBoolean(FROM_SPAWNER) || GuardianBossEntity.isHelper(dead) ? SPAWNER_SHARE : 1;
        JobSources.Source source = JobSources.find(Way.KILL, ForgeRegistries.ENTITY_TYPES.getKey(dead.getType()));
        if (source == null && dead.getType().is(Tags.EntityTypes.BOSSES)) source = JobSources.find(Way.BOSS, null);
        if (source != null) pay(player, source, share);
        // the other monsters, by their health
        else if (dead instanceof Enemy) Jobs.work(player, Job.HUNTER, share * Math.min(100.0D, dead.getMaxHealth() * 0.7D));
    }

    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) pay(player, JobSources.find(Way.CRAFT, ForgeRegistries.ITEMS.getKey(event.getCrafting().getItem())), event.getCrafting().getCount());
    }

    @SubscribeEvent
    public static void onSmelt(PlayerEvent.ItemSmeltedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) pay(player, JobSources.find(Way.SMELT, ForgeRegistries.ITEMS.getKey(event.getSmelting().getItem())), event.getSmelting().getCount());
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
        pay(player, JobSources.find(Way.BREW, null), 1);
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
