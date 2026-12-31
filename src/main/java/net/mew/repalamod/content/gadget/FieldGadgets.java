package net.mew.repalamod.content.gadget;

import net.mew.repalamod.content.faction.FactionEvents;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.material.ModArmorMaterial;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.function.Predicate;

/** Gadgets that act on what stands around. The sources describe none of them: every number here is a choice of this mod. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class FieldGadgets {
    private static final String BIONIC = "repalamod_bionic";
    private static final float EGG_CHANCE = 0.2F, EGG_CHANCE_PER_LOOTING = 0.05F, MONEY_CHANCE = 0.05F;

    private FieldGadgets() {}

    /** Counts the containers and the spawners of the chunk, from top to bottom. */
    public static boolean analyseChunk(ServerPlayer player, ItemStack stack) {
        int containers = 0, spawners = 0;
        for (BlockEntity entity : player.serverLevel().getChunkAt(player.blockPosition()).getBlockEntities().values()) {
            if (entity instanceof SpawnerBlockEntity) spawners++;
            else if (entity.getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent()) containers++;
        }
        player.displayClientMessage(Component.translatable("message.repalamod.chunk_analyser", containers, spawners), true);
        return true;
    }

    /** A golem that never turns against players, in front of the one who calls it. */
    public static boolean raiseGolem(ServerPlayer player, ItemStack stack) {
        ServerLevel level = player.serverLevel();
        BlockPos place = player.blockPosition().relative(player.getDirection(), 2);
        IronGolem golem = EntityType.IRON_GOLEM.create(level);
        if (golem == null) return false;
        golem.moveTo(place.getX() + 0.5D, place.getY(), place.getZ() + 0.5D, player.getYRot() + 180.0F, 0.0F);
        if (!level.noCollision(golem) || !FactionEvents.mayBuild(player, level, place)) return false;
        golem.setPlayerCreated(true);
        level.addFreshEntity(golem);
        level.playSound(null, place, SoundEvents.IRON_GOLEM_REPAIR, SoundSource.PLAYERS, 1.0F, 0.8F);
        return true;
    }

    /** Everything the player is allowed to hurt, except the animals of the players. */
    static List<LivingEntity> targets(ServerPlayer player, double range, Predicate<LivingEntity> wanted) {
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range), target -> target != player
                && target.isAlive() && wanted.test(target) && !target.isAlliedTo(player) && (!(target instanceof Player other) || player.canHarmPlayer(other)));
    }

    /** Throws back what is close, in flames. */
    public static boolean knock(ServerPlayer player, ItemStack stack) {
        List<LivingEntity> targets = targets(player, 5.0D, target -> true);
        for (LivingEntity target : targets) {
            target.knockback(1.8D, player.getX() - target.getX(), player.getZ() - target.getZ());
            target.hurtMarked = true;
            target.setSecondsOnFire(4);
        }
        player.serverLevel().sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.5D, player.getZ(), 60, 2.0D, 0.3D, 2.0D, 0.05D);
        play(player, SoundEvents.BLAZE_SHOOT, 0.7F);
        return !targets.isEmpty();
    }

    /** Gives heart to the player and to the team. */
    public static boolean beatDrum(ServerPlayer player, ItemStack stack) {
        for (ServerPlayer friend : player.serverLevel().getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(16.0D))) {
            if (friend != player && !friend.isAlliedTo(player)) continue;
            friend.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300));
            friend.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300));
        }
        play(player, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.6F);
        return true;
    }

    public static boolean callDolphins(ServerPlayer player, ItemStack stack) {
        player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 1200));
        player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 1200));
        play(player, SoundEvents.DOLPHIN_AMBIENT, 1.0F);
        return true;
    }

    /** Pulls the creature aimed at. Bosses and players do not follow. */
    public static boolean throwLasso(ServerPlayer player, ItemStack stack) {
        double range = 16.0D;
        Vec3 eyes = player.getEyePosition(), reach = player.getViewVector(1.0F).scale(range);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eyes, eyes.add(reach), player.getBoundingBox().expandTowards(reach).inflate(1.0D),
                target -> target instanceof Mob && !target.getType().is(Tags.EntityTypes.BOSSES) && player.hasLineOfSight(target), range * range);
        if (hit == null) return false;
        Entity target = hit.getEntity();
        Vec3 pull = player.position().subtract(target.position());
        target.setDeltaMovement(pull.scale(0.18D).add(0.0D, 0.25D, 0.0D));
        target.hurtMarked = true;
        play(player, SoundEvents.LEASH_KNOT_PLACE, 1.0F);
        return true;
    }

    /** Throws the first splash potion of the inventory, three times as far as by hand. */
    public static boolean launchPotion(ServerPlayer player, ItemStack stack) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack potion = player.getInventory().getItem(slot);
            if (!(potion.getItem() instanceof ThrowablePotionItem)) continue;
            ThrownPotion thrown = new ThrownPotion(player.level(), player);
            thrown.setItem(potion.copyWithCount(1));
            thrown.shootFromRotation(player, player.getXRot(), player.getYRot(), -5.0F, 1.5F, 0.5F);
            player.level().addFreshEntity(thrown);
            if (!player.getAbilities().instabuild) potion.shrink(1);
            play(player, SoundEvents.CROSSBOW_SHOOT, 0.9F);
            return true;
        }
        player.displayClientMessage(Component.translatable("message.repalamod.potion_launcher"), true);
        return false;
    }

    public static boolean throwBionicSnowball(ServerPlayer player, ItemStack stack) {
        Snowball ball = new Snowball(player.level(), player);
        ball.setItem(new ItemStack(ModItems.BIONIC_SNOWBALL.get()));
        ball.getPersistentData().putBoolean(BIONIC, true);
        ball.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 2.5F, 0.3F);
        player.level().addFreshEntity(ball);
        play(player, SoundEvents.SNOWBALL_THROW, 0.7F);
        return true;
    }

    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        if (event.getProjectile().level().isClientSide || !event.getProjectile().getPersistentData().getBoolean(BIONIC)) return;
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target)) return;
        Entity thrower = event.getProjectile().getOwner();
        if (resists(target)) {
            // given back: it would have been wasted
            if (thrower instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.repalamod.bionic_snowball").withStyle(ChatFormatting.RED), true);
                ItemStack back = new ItemStack(ModItems.BIONIC_SNOWBALL.get());
                if (!player.isCreative() && !player.getInventory().add(back)) player.drop(back, false);
            }
            return;
        }
        target.invulnerableTime = 0;
        if (target.hurt(target.damageSources().thrown(event.getProjectile(), thrower), 0.01F) && target.isAlive()) target.setHealth(1.0F);
    }

    /** Bosses, and whoever wears endium or ancient armour. */
    private static boolean resists(LivingEntity target) {
        if (target.getType().is(Tags.EntityTypes.BOSSES) || target instanceof WitherBoss) return true;
        for (ItemStack worn : target.getArmorSlots()) if (worn.getItem() instanceof ArmorItem armor && (armor.getMaterial() == ModArmorMaterial.ENDIUM || armor.getMaterial() == ModArmorMaterial.ANTIQUE)) return true;
        return false;
    }

    /** Drinks the water and the lava close to the player, where the player may break blocks. */
    public static boolean drain(ServerPlayer player, ItemStack stack) {
        ServerLevel level = player.serverLevel();
        BlockPos center = player.blockPosition();
        int drained = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-3, -2, -3), center.offset(3, 3, 3))) {
            if (!(level.getBlockState(pos).getBlock() instanceof LiquidBlock) || !FactionEvents.mayBuild(player, level, pos)) continue;
            if (ForgeHooks.onBlockBreakEvent(level, player.gameMode.getGameModeForPlayer(), player, pos) < 0) continue;
            level.setBlockAndUpdate(pos.immutable(), Blocks.AIR.defaultBlockState()); // removeBlock would leave the liquid
            drained++;
        }
        if (drained > 0) play(player, SoundEvents.BUCKET_FILL, 0.6F);
        return drained > 0;
    }

    /** {@code count} bad effects go away, the longest first. */
    public static GadgetItem.Action purify(int count, boolean heals) {
        return (player, stack) -> {
            List<MobEffect> bad = player.getActiveEffects().stream().filter(effect -> effect.getEffect().getCategory() == MobEffectCategory.HARMFUL)
                    .sorted((a, b) -> Integer.compare(b.getDuration(), a.getDuration())).limit(count).map(MobEffectInstance::getEffect).toList();
            if (bad.isEmpty() && !heals) return false;
            bad.forEach(player::removeEffect);
            if (heals) player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
            play(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F);
            return true;
        };
    }

    /** The capture sword turns some of its kills into eggs, for the spawners. The money stone finds emeralds on monsters. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer) || dead instanceof Player || !Profiles.server().is(Toggle.GADGETS)) return;
        if (event.getSource().getDirectEntity() == killer && killer.getMainHandItem().is(ModItems.CAPTURE_SWORD.get()) && !dead.getType().is(Tags.EntityTypes.BOSSES)
                && killer.getRandom().nextFloat() < EGG_CHANCE + EGG_CHANCE_PER_LOOTING * event.getLootingLevel()) {
            SpawnEggItem egg = ForgeSpawnEggItem.fromEntityType(dead.getType());
            if (egg != null) drop(event, new ItemStack(egg));
        }
        if (dead instanceof Enemy && killer.getInventory().contains(new ItemStack(ModItems.MONEY_STONE.get())) && killer.getRandom().nextFloat() < MONEY_CHANCE) {
            drop(event, new ItemStack(Items.EMERALD));
        }
    }

    private static void drop(LivingDropsEvent event, ItemStack stack) {
        LivingEntity dead = event.getEntity();
        event.getDrops().add(new ItemEntity(dead.level(), dead.getX(), dead.getY(), dead.getZ(), stack));
    }

    private static void play(ServerPlayer player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1.0F, pitch);
    }
}
