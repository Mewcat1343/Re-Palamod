package net.mew.repalamod.content.stone;

import net.mew.repalamod.content.consumable.XpBoost;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/** Never wears out, but needs a long rest between two uses. */
public class LegendaryStoneItem extends Item {
    public enum Power {
        /** Weakens and slows the monsters around. */
        CHAOS(180) {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                List<LivingEntity> targets = player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(12.0D), Enemy.class::isInstance);
                for (LivingEntity target : targets) {
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 1), player);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 2), player);
                }
                return !targets.isEmpty();
            }
        },
        FORTUNE(600) {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                return effect(player, MobEffects.LUCK, 300, 2);
            }
        },
        /** Back to the bed or respawn anchor, in the dimension where it is. */
        TELEPORTATION(600) {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                BlockPos bed = player.getRespawnPosition();
                ServerLevel level = player.server.getLevel(player.getRespawnDimension());
                if (bed == null || level == null) return refuse(player);
                Optional<Vec3> place = Player.findRespawnPositionAndUseSpawnBlock(level, bed, player.getRespawnAngle(), player.isRespawnForced(), true);
                if (place.isEmpty()) return refuse(player);
                player.stopRiding();
                player.teleportTo(level, place.get().x, place.get().y, place.get().z, player.getYRot(), player.getXRot());
                player.resetFallDistance();
                return true;
            }

            private boolean refuse(ServerPlayer player) {
                player.displayClientMessage(Component.translatable("block.minecraft.spawn.not_valid"), true);
                return false;
            }
        },
        JOBS(1200) {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                if (XpBoost.factor(player) > 1) return false;
                XpBoost.give(player, 2, 5);
                return true;
            }
        },
        POWER(300) {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                return effect(player, MobEffects.DAMAGE_BOOST, 30, 1);
            }
        },
        INVISIBILITY(300) {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                return effect(player, MobEffects.INVISIBILITY, 60, 0);
            }
        },
        /** Night belongs to the player. */
        HALLOWEEN(300) {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                return effect(player, MobEffects.NIGHT_VISION, 60, 0) | effect(player, MobEffects.INVISIBILITY, 30, 0);
            }
        },
        SHATTERED(300) {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                return effect(player, MobEffects.NIGHT_VISION, 30, 0) | effect(player, MobEffects.INVISIBILITY, 10, 0);
            }
        },
        CHRISTMAS(300) {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                return effect(player, MobEffects.REGENERATION, 10, 1) | effect(player, MobEffects.ABSORPTION, 60, 1);
            }
        },
        /** The strongest, for three hearts of the player. Refuses to kill. */
        CORRUPTED(240) {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                if (player.getHealth() <= 6.0F) return false;
                player.hurt(player.damageSources().magic(), 6.0F);
                return effect(player, MobEffects.DAMAGE_BOOST, 30, 2) | effect(player, MobEffects.MOVEMENT_SPEED, 30, 2);
            }
        },
        /** Becomes one of the others. */
        RANDOM(0) {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                List<Item> stones = List.of(ModItems.LEGENDARY_STONE_OF_CHAOS.get(), ModItems.LEGENDARY_STONE_OF_FORTUNE.get(), ModItems.LEGENDARY_STONE_OF_TELEPORTATION.get(),
                        ModItems.LEGENDARY_STONE_OF_JOBS.get(), ModItems.LEGENDARY_STONE_OF_POWER.get(), ModItems.LEGENDARY_STONE_OF_INVISIBILITY.get());
                ItemStack result = new ItemStack(stones.get(player.getRandom().nextInt(stones.size())));
                stack.shrink(1);
                if (!player.getInventory().add(result)) player.drop(result, false);
                return true;
            }
        };

        final int cooldownSeconds;

        Power(int cooldownSeconds) {
            this.cooldownSeconds = cooldownSeconds;
        }

        abstract boolean use(ServerPlayer player, ItemStack stack);

        static boolean effect(ServerPlayer player, MobEffect effect, int seconds, int amplifier) {
            return player.addEffect(new MobEffectInstance(effect, seconds * 20, amplifier));
        }
    }

    private final Power power;

    public LegendaryStoneItem(Properties properties, Power power) {
        super(properties.stacksTo(1));
        this.power = power;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!Profiles.of(level).is(Toggle.LEGENDARY_STONES)) {
            player.displayClientMessage(Component.translatable("message.repalamod.disabled").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.success(stack);
        if (!power.use(serverPlayer, stack)) return InteractionResultHolder.fail(stack);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
        if (power.cooldownSeconds > 0) player.getCooldowns().addCooldown(this, power.cooldownSeconds * 20);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
    }
}
