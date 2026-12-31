package net.mew.repalamod.content.tool;

import net.mew.repalamod.content.machine.PalamachineRecipe;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A stick with a power, then a pause before it can be used again. */
public class PowerStickItem extends Item {
    /** Each power returns false when it could not be used: nothing is then spent. */
    public enum Power {
        HEAL {
            @Override
            boolean use(Level level, Player player) {
                if (player.getHealth() >= player.getMaxHealth()) return false;
                player.heal(6.0F);
                return true;
            }
        },
        SPEED {
            @Override
            boolean use(Level level, Player player) {
                return effect(player, MobEffects.MOVEMENT_SPEED, 20, 1);
            }
        },
        STRENGTH {
            @Override
            boolean use(Level level, Player player) {
                return effect(player, MobEffects.DAMAGE_BOOST, 20, 0);
            }
        },
        /** Strikes everything close in front of the player. */
        DAMAGE {
            @Override
            boolean use(Level level, Player player) {
                Vec3 look = player.getLookAngle();
                AABB area = player.getBoundingBox().inflate(STRIKE_RANGE, 1.0D, STRIKE_RANGE);
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area, target -> target != player && !target.isAlliedTo(player)
                        && !(target instanceof TamableAnimal pet && pet.isOwnedBy(player))
                        && target.position().subtract(player.position()).dot(look) > 0 && player.hasLineOfSight(target));
                boolean struck = false;
                for (LivingEntity target : targets) struck |= target.hurt(level.damageSources().playerAttack(player), STRIKE_DAMAGE);
                return struck;
            }
        },
        JUMP {
            @Override
            boolean use(Level level, Player player) {
                return effect(player, MobEffects.JUMP, 20, 1);
            }
        },
        HYPERJUMP {
            @Override
            boolean use(Level level, Player player) {
                if (!player.onGround()) return false;
                Vec3 look = player.getLookAngle();
                player.setDeltaMovement(look.x * 0.6D, 1.5D, look.z * 0.6D);
                player.hurtMarked = true;
                return effect(player, MobEffects.SLOW_FALLING, 6, 0);
            }
        },
        TELEPORTATION {
            @Override
            boolean use(Level level, Player player) {
                Vec3 eyes = player.getEyePosition();
                BlockHitResult hit = level.clip(new ClipContext(eyes, eyes.add(player.getLookAngle().scale(TELEPORT_RANGE)),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                if (hit.getType() != HitResult.Type.BLOCK) return false;
                BlockPos target = hit.getBlockPos().relative(hit.getDirection());
                Vec3 feet = Vec3.atBottomCenterOf(target);
                if (!level.mayInteract(player, target) || !level.noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(feet))) return false;
                player.stopRiding();
                player.teleportTo(feet.x, feet.y, feet.z);
                player.resetFallDistance();
                return true;
            }
        },
        GODS {
            @Override
            boolean use(Level level, Player player) {
                player.heal(6.0F);
                effect(player, MobEffects.MOVEMENT_SPEED, 20, 1);
                effect(player, MobEffects.DAMAGE_BOOST, 20, 0);
                effect(player, MobEffects.ABSORPTION, 20, 1);
                effect(player, MobEffects.REGENERATION, 20, 1);
                return effect(player, MobEffects.JUMP, 20, 1);
            }
        };

        private static final double TELEPORT_RANGE = 24.0D;
        private static final double STRIKE_RANGE = 4.0D;
        private static final float STRIKE_DAMAGE = 8.0F;

        abstract boolean use(Level level, Player player);

        static boolean effect(Player player, MobEffect effect, int seconds, int amplifier) {
            return player.addEffect(new MobEffectInstance(effect, seconds * 20, amplifier));
        }
    }

    /** Seconds between two uses, and how often the Palamachine can repair a stick: both from the wiki. */
    private static final int COOLDOWN_SECONDS = 30, MAX_REPAIRS = 5;
    private final Power power;

    public PowerStickItem(Properties properties, Power power) {
        super(properties);
        this.power = power;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!Profiles.of(level).is(Toggle.POWER_STICKS)) {
            player.displayClientMessage(Component.translatable("message.repalamod.disabled").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (!power.use(level, player)) return InteractionResultHolder.fail(stack);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
        player.getCooldowns().addCooldown(this, COOLDOWN_SECONDS * 20);
        stack.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(hand));
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.repalamod.stick.uses", stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage()).withStyle(ChatFormatting.GRAY));
        if (power != Power.TELEPORTATION) {
            lines.add(Component.translatable("tooltip.repalamod.stick.repairs", PalamachineRecipe.repairs(stack), MAX_REPAIRS).withStyle(ChatFormatting.GRAY));
        }
    }
}
