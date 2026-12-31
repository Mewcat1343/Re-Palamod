package net.mew.repalamod.content.armor;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.material.ModArmorMaterial;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Powers of the single pieces that an effect or an attribute cannot describe. The motions run on both sides: the client
 * moves its own player, the server forgets the fall.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class LegendaryArmors {
    private static final UUID SKATING = UUID.fromString("c1c0a2f4-9f0c-4c0b-93a5-4c9d1b3e7a10");
    private static final double SKATE_SPEED = 0.45D, SINK = 0.05D, MIN_BOUNCE = 0.45D, BOUNCE = 0.8D;
    private static final int CAVE_DEPTH = 50;

    private LegendaryArmors() {}

    private static boolean on(Player player) {
        return Profiles.of(player.level()).is(Toggle.LEGENDARY_GEAR);
    }

    public static boolean wears(Player player, EquipmentSlot slot, Supplier<Item> item) {
        return player.getItemBySlot(slot).is(item.get()) && on(player);
    }

    /** Dark and low enough for the lamp of the cave helmet. */
    static boolean inCave(Player player) {
        return player.getBlockY() < CAVE_DEPTH && player.level().getBrightness(LightLayer.SKY, player.blockPosition()) == 0;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase == TickEvent.Phase.START) {
            // read before the move that stops the fall
            player.getPersistentData().putDouble("repalamod_fall", player.onGround() ? 0.0D : player.getDeltaMovement().y);
            return;
        }
        if (wears(player, EquipmentSlot.HEAD, ModItems.SLIMY_HELMET)) bounce(player);
        if (wears(player, EquipmentSlot.FEET, ModItems.WEIGHTED_BOOTS) && player.isInWater() && !player.isSwimming() && !player.getAbilities().flying) {
            player.setDeltaMovement(player.getDeltaMovement().add(0.0D, -SINK, 0.0D));
        }
        if (player instanceof ServerPlayer && player.tickCount % 5 == 0) skate(player);
    }

    private static void bounce(Player player) {
        double fall = -player.getPersistentData().getDouble("repalamod_fall");
        if (!player.onGround() || fall < MIN_BOUNCE || player.isShiftKeyDown()) return;
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, fall * BOUNCE, motion.z);
        player.setOnGround(false);
        player.level().playSound(player, player.blockPosition(), SoundEvents.SLIME_BLOCK_FALL, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** Smooth ground only: neither earth nor sand nor snow. */
    private static void skate(Player player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        BlockPos below = player.getOnPos();
        boolean rolling = wears(player, EquipmentSlot.FEET, ModItems.ROLLER_SKATES) && player.onGround() && !player.level().getBlockState(below).is(BlockTags.MINEABLE_WITH_SHOVEL);
        boolean had = speed.getModifier(SKATING) != null;
        // in the air the speed is kept, or each jump would brake
        if (!rolling && had && !player.onGround() && wears(player, EquipmentSlot.FEET, ModItems.ROLLER_SKATES)) return;
        if (rolling && !had) speed.addTransientModifier(new AttributeModifier(SKATING, "Roller skates", SKATE_SPEED, AttributeModifier.Operation.MULTIPLY_BASE));
        if (!rolling && had) speed.removeModifier(SKATING);
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (wears(player, EquipmentSlot.HEAD, ModItems.SLIMY_HELMET)) event.setDamageMultiplier(0.0F);
        else if (wears(player, EquipmentSlot.CHEST, ModItems.JUMP_CHEST)) event.setDamageMultiplier(event.getDamageMultiplier() * 0.5F);
    }

    /** Those of a tournament team do not wound each other. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player victim) || !(event.getSource().getEntity() instanceof Player attacker) || victim == attacker || !on(victim)) return;
        for (ModArmorMaterial team : new ModArmorMaterial[] {ModArmorMaterial.TOURNAMENT_BLUE, ModArmorMaterial.TOURNAMENT_RED}) {
            if (wearsSet(victim, team) && wearsSet(attacker, team)) event.setCanceled(true);
        }
    }

    private static boolean wearsSet(Player player, ModArmorMaterial material) {
        for (ItemStack piece : player.getArmorSlots()) {
            if (!(piece.getItem() instanceof ArmorItem armor) || armor.getMaterial() != material) return false;
        }
        return true;
    }

    /** The undead take the wearer for one of theirs, until they are hit. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Mob mob && mob.getMobType() == MobType.UNDEAD && event.getNewTarget() instanceof Player player
                && wearsSet(player, ModArmorMaterial.INVOKER) && on(player) && mob.getLastHurtByMob() != player && !mob.getType().is(Tags.EntityTypes.BOSSES)) event.setCanceled(true);
    }
}
