package net.mew.repalamod.content.expedition;

import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.registry.DecorBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;

/** The six enemies of a dungeon of Paladium, each with its part to play. */
enum DungeonFoe {
    /** Runs straight at the players. */
    MELEE(1.0D, 1.0D, 1.0D),
    /** Hurts nobody: helps the others and hinders the players. */
    MAGE(0.8D, 0.0D, 1.0D),
    RANGED(0.9D, 1.0D, 1.0D),
    FLYING(0.8D, 0.8D, 1.0D),
    /** Jumps on whoever comes near. */
    ASSASSIN(0.7D, 1.2D, 1.25D),
    TANK(2.6D, 1.4D, 0.8D);

    /** Yellow, orange, red then black: the harder they are. */
    static final int[] SHADES = {0xFFD21F, 0xFF7A1A, 0xD62020, 0x1C1C22};
    private static final ChatFormatting[] NAMES = {ChatFormatting.YELLOW, ChatFormatting.GOLD, ChatFormatting.RED, ChatFormatting.DARK_GRAY};
    static final double STEP = 0.4D;

    final double health, blow, speed;

    DungeonFoe(double health, double blow, double speed) {
        this.health = health;
        this.blow = blow;
        this.speed = speed;
    }

    /** The assassins and the tanks only come in the larger dungeons. */
    static List<DungeonFoe> of(int size) {
        return size == 1 ? List.of(MELEE, MELEE, RANGED, MAGE, FLYING) : List.of(MELEE, MELEE, MELEE, RANGED, RANGED, MAGE, FLYING, ASSASSIN, TANK);
    }

    EntityType<? extends Mob> type(BossKind dungeon) {
        return switch (this) {
            case MELEE -> dungeon == BossKind.MANELIOS ? EntityType.DROWNED : dungeon == BossKind.VITALYS ? EntityType.HUSK : EntityType.ZOMBIE;
            case MAGE -> EntityType.WITCH;
            case RANGED -> dungeon == BossKind.TALIKUS ? EntityType.PILLAGER : dungeon == BossKind.MANELIOS ? EntityType.STRAY : EntityType.SKELETON;
            case FLYING -> dungeon == BossKind.VITALYS ? EntityType.BLAZE : EntityType.VEX;
            case ASSASSIN -> dungeon == BossKind.TALIKUS ? EntityType.CAVE_SPIDER : EntityType.HUSK;
            case TANK -> dungeon == BossKind.VITALYS ? EntityType.WITHER_SKELETON : EntityType.ZOMBIE;
        };
    }

    /** Its clothes, its name and its habits. {@code shade} goes from 0 to 3. */
    void prepare(Mob mob, BossKind dungeon, int shade) {
        mob.setCustomName(Component.translatable("expedition.repalamod.foe." + name().toLowerCase(Locale.ROOT)).withStyle(NAMES[shade]));
        multiply(mob, Attributes.MOVEMENT_SPEED, speed);
        int skin = switch (dungeon) {
            case NIMBRIA -> 0x4B4055;
            case TALIKUS -> 0x3C7A2C;
            case VITALYS -> 0xE0641A;
            default -> 0x2B79BE;
        };
        if (this != FLYING && this != MAGE) {
            mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(head(dungeon, shade)));
            mob.setItemSlot(EquipmentSlot.CHEST, this == TANK ? new ItemStack(Items.IRON_CHESTPLATE) : dyed(Items.LEATHER_CHESTPLATE, skin));
            mob.setItemSlot(EquipmentSlot.LEGS, dyed(Items.LEATHER_LEGGINGS, skin));
            mob.setItemSlot(EquipmentSlot.FEET, dyed(Items.LEATHER_BOOTS, SHADES[shade]));
        }
        switch (this) {
            case MELEE -> mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(dungeon == BossKind.NIMBRIA ? Items.IRON_PICKAXE : dungeon == BossKind.TALIKUS ? Items.IRON_HOE : Items.IRON_SWORD));
            case TANK -> {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
                AttributeInstance steady = mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
                if (steady != null) steady.setBaseValue(1.0D);
            }
            case ASSASSIN -> {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
                mob.goalSelector.addGoal(1, new LeapAtTargetGoal(mob, 0.6F));
            }
            case MAGE -> {
                mob.goalSelector.removeAllGoals(goal -> true);
                if (mob instanceof PathfinderMob walker) {
                    mob.goalSelector.addGoal(1, new AvoidEntityGoal<>(walker, Player.class, 7.0F, 1.0D, 1.2D));
                    mob.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(walker, 0.8D));
                }
                mob.goalSelector.addGoal(3, new LookAtPlayerGoal(mob, Player.class, 16.0F));
            }
            default -> {}
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) mob.setDropChance(slot, 0.0F);
        mob.setCanPickUpLoot(false);
    }

    /** A stone of the dungeon on the shoulders, lit with the colour of its strength in Nimbria. */
    private static Item head(BossKind dungeon, int shade) {
        return switch (dungeon) {
            case NIMBRIA -> DecorBlocks.get(shade == 0 ? "chiseled_frost_stone" : shade == 1 ? "orange_dark_frost_tiles" : shade == 2 ? "red_gem_frost_stone" : "purple_dark_frost_tiles").asItem();
            case TALIKUS -> DecorBlocks.get(shade < 2 ? "talikus_chiseled_planks_1" : "talikus_mossy_log").asItem();
            case VITALYS -> shade < 2 ? Items.MAGMA_BLOCK : DecorBlocks.get("vitalys_red_bricks").asItem();
            default -> shade < 2 ? Items.BLUE_STAINED_GLASS : DecorBlocks.get("sea_stone_bricks").asItem();
        };
    }

    private static ItemStack dyed(Item item, int color) {
        ItemStack stack = new ItemStack(item);
        ((DyeableLeatherItem) item).setColor(stack, color);
        return stack;
    }

    static void multiply(Mob mob, net.minecraft.world.entity.ai.attributes.Attribute attribute, double factor) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(instance.getBaseValue() * factor);
    }

    /** Every few seconds: strength for its friends, or a bad moment for the nearest player. */
    static void cast(ServerLevel level, Mob mage, List<Mob> friends, List<ServerPlayer> team) {
        boolean help = mage.getRandom().nextBoolean();
        level.sendParticles(ParticleTypes.WITCH, mage.getX(), mage.getY() + 1.6D, mage.getZ(), 20, 0.4D, 0.4D, 0.4D, 0.0D);
        mage.playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, help ? 1.2F : 0.8F);
        if (help) {
            for (Mob friend : friends) {
                if (friend == mage || friend.distanceToSqr(mage) > 100) continue;
                friend.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100));
                friend.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100));
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, friend.getX(), friend.getY() + 1.0D, friend.getZ(), 6, 0.3D, 0.5D, 0.3D, 0.0D);
            }
            return;
        }
        LivingEntity near = null;
        for (ServerPlayer player : team) if (mage.hasLineOfSight(player) && (near == null || player.distanceToSqr(mage) < near.distanceToSqr(mage))) near = player;
        if (near == null) return;
        MobEffect effect = List.of(MobEffects.MOVEMENT_SLOWDOWN, MobEffects.WEAKNESS, MobEffects.BLINDNESS).get(mage.getRandom().nextInt(3));
        near.addEffect(new MobEffectInstance(effect, 60), mage);
    }

    /** From above; the blazes of Vitalys have their own fire. */
    static void shoot(ServerLevel level, Mob flyer, double blow) {
        LivingEntity target = flyer.getTarget();
        if (flyer.getType() == EntityType.BLAZE || target == null || !flyer.hasLineOfSight(target)) return;
        Arrow arrow = new Arrow(level, flyer);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setBaseDamage(blow);
        Vec3 way = target.getEyePosition().subtract(arrow.position());
        arrow.shoot(way.x, way.y + way.horizontalDistance() * 0.12D, way.z, 1.4F, 4.0F);
        level.addFreshEntity(arrow);
        flyer.playSound(SoundEvents.VEX_CHARGE, 1.0F, 1.0F);
    }
}
