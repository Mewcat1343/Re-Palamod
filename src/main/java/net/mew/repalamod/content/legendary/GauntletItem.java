package net.mew.repalamod.content.legendary;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Slow and heavy: its blows push far, and a right click strikes the ground. */
public class GauntletItem extends Item {
    private static final double SLAM_RADIUS = 4.5D;
    private static final float SLAM_DAMAGE = 6.0F;
    private static final int SLAM_COOLDOWN = 160;
    private final Multimap<Attribute, AttributeModifier> attributes;

    public GauntletItem(Properties properties, double damage) {
        super(properties);
        attributes = ImmutableMultimap.of(
                Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", damage - 1.0D, AttributeModifier.Operation.ADDITION),
                Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", -2.8D, AttributeModifier.Operation.ADDITION),
                Attributes.ATTACK_KNOCKBACK, new AttributeModifier("Gauntlet", 1.5D, AttributeModifier.Operation.ADDITION));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? attributes : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.onGround() || !Profiles.of(level).is(Toggle.LEGENDARY_GEAR)) return InteractionResultHolder.pass(stack);
        if (level instanceof ServerLevel server) {
            for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(SLAM_RADIUS, 1.5D, SLAM_RADIUS))) {
                if (target == player || target.isAlliedTo(player) || target instanceof TamableAnimal pet && pet.isOwnedBy(player) || player.distanceToSqr(target) > SLAM_RADIUS * SLAM_RADIUS) continue;
                if (target.hurt(player.damageSources().playerAttack(player), SLAM_DAMAGE)) {
                    target.knockback(1.6D, player.getX() - target.getX(), player.getZ() - target.getZ());
                    target.push(0.0D, 0.35D, 0.0D);
                }
            }
            for (int i = 0; i < 24; i++) {
                double angle = Math.PI * i / 12;
                server.sendParticles(ParticleTypes.CLOUD, player.getX() + Math.cos(angle) * 1.5D, player.getY() + 0.1D, player.getZ() + Math.sin(angle) * 1.5D, 0, Math.cos(angle), 0.05D, Math.sin(angle), 0.35D);
            }
            server.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6F, 1.5F);
            stack.hurtAndBreak(2, player, broken -> broken.broadcastBreakEvent(hand));
        }
        player.getCooldowns().addCooldown(this, SLAM_COOLDOWN);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, broken -> broken.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(ModItems.ENDIUM_INGOT.get());
    }

    @Override
    public int getEnchantmentValue() {
        return 12;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
    }
}
