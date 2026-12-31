package net.mew.repalamod.content.stone;

import org.jetbrains.annotations.Nullable;
import java.util.Arrays;
import java.util.Collections;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.RealRest;
import net.mew.repalamod.content.job.Job;
import net.mew.repalamod.content.job.Jobs;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModEffects;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** Never wears out, but rests a day between two uses, by the clock of the real world. */
public class LegendaryStoneItem extends Item {
    public enum Power {
        /** Mixes the inventories of the players around. */
        CHAOS {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                List<Player> targets = player.level().getEntitiesOfClass(Player.class, player.getBoundingBox().inflate(10.0D),
                        other -> other != player && !other.isSpectator() && !other.isCreative() && player.canHarmPlayer(other));
                for (Player target : targets) {
                    Collections.shuffle(target.getInventory().items, new java.util.Random(player.getRandom().nextLong()));
                    target.getInventory().setChanged();
                    target.containerMenu.broadcastChanges();
                    target.displayClientMessage(Component.translatable("message.repalamod.stone.chaos.victim", player.getDisplayName()).withStyle(ChatFormatting.RED), false);
                }
                return !targets.isEmpty() || refuse(player, "chaos");
            }
        },
        /** From 2 to 25 blocks of one ore, from coal to paladium. */
        FORTUNE {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                List<Item> blocks = List.of(Items.COAL_BLOCK, Items.IRON_BLOCK, Items.GOLD_BLOCK, Items.DIAMOND_BLOCK, item("amethyst_block"), item("titane_block"), item("paladium_block"));
                ItemStack found = new ItemStack(blocks.get(Math.min(player.getRandom().nextInt(100) / 15, blocks.size() - 1)), 2 + player.getRandom().nextInt(24));
                player.sendSystemMessage(Component.translatable("message.repalamod.stone.fortune", found.getCount(), found.getHoverName()).withStyle(ChatFormatting.GOLD));
                if (!player.getInventory().add(found)) player.drop(found, false);
                return true;
            }

            private static Item item(String id) {
                return ForgeRegistries.ITEMS.getValue(RepalamodMod.id(id));
            }
        },
        /** Somewhere in the world, on dry land. From a world with a roof, somewhere in the first one. */
        TELEPORTATION {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                ServerLevel level = player.serverLevel().dimensionType().hasCeiling() ? player.server.overworld() : player.serverLevel();
                ChunkGenerator generator = level.getChunkSource().getGenerator();
                for (int attempt = 0; attempt < 40; attempt++) {
                    int x = player.getRandom().nextInt(2 * FAR) - FAR, z = player.getRandom().nextInt(2 * FAR) - FAR;
                    if (!level.getWorldBorder().isWithinBounds(x, z)) continue;
                    // the shape of the land is known before the chunk is made
                    int ground = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, level.getChunkSource().randomState());
                    if (ground <= Math.max(level.getMinBuildHeight() + 1, level == player.server.overworld() ? level.getSeaLevel() : 0)) continue;
                    level.getChunk(x >> 4, z >> 4);
                    BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
                    if (top.getY() <= level.getMinBuildHeight() || !level.getFluidState(top.below()).isEmpty()) continue;
                    player.stopRiding();
                    player.teleportTo(level, x + 0.5D, top.getY(), z + 0.5D, player.getYRot(), player.getXRot());
                    player.resetFallDistance();
                    return true;
                }
                return refuse(player, "teleportation");
            }
        },
        /** Much experience in one job. */
        JOBS {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                if (!Profiles.server().is(Toggle.JOBS)) {
                    player.giveExperiencePoints(1000);
                    return true;
                }
                List<Job> open = Arrays.stream(Job.values()).filter(job -> !Jobs.finished(player, job)).toList();
                if (open.isEmpty()) return refuse(player, "jobs");
                Jobs.give(player, open.get(player.getRandom().nextInt(open.size())), JOB_XP);
                return true;
            }
        },
        /** Sulfuric water does nothing. */
        POWER {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                return effect(player, ModEffects.SULFURIC_PROTECTION.get(), 300, 0);
            }
        },
        /** With the armour and what is held. */
        INVISIBILITY {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                return effect(player, MobEffects.INVISIBILITY, 600, 0) | effect(player, ModEffects.TRUE_INVISIBILITY.get(), 600, 0);
            }
        },
        /** Night belongs to the player. */
        HALLOWEEN {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                return effect(player, MobEffects.NIGHT_VISION, 60, 0) | effect(player, MobEffects.INVISIBILITY, 30, 0);
            }
        },
        SHATTERED {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                return effect(player, MobEffects.NIGHT_VISION, 30, 0) | effect(player, MobEffects.INVISIBILITY, 10, 0);
            }
        },
        CHRISTMAS {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                return effect(player, MobEffects.REGENERATION, 10, 1) | effect(player, MobEffects.ABSORPTION, 60, 1);
            }
        },
        /** The strongest, for three hearts of the player. Refuses to kill. */
        CORRUPTED {
            @Override
            boolean use(ServerPlayer player, ItemStack stack) {
                if (player.getHealth() <= 6.0F) return false;
                player.hurt(player.damageSources().magic(), 6.0F);
                return effect(player, MobEffects.DAMAGE_BOOST, 30, 2) | effect(player, MobEffects.MOVEMENT_SPEED, 30, 2);
            }
        },
        /** Becomes one of the others. */
        RANDOM {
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

        private static final int FAR = 25_000, JOB_XP = 5000;

        abstract boolean use(ServerPlayer player, ItemStack stack);

        static boolean effect(ServerPlayer player, MobEffect effect, int seconds, int amplifier) {
            return player.addEffect(new MobEffectInstance(effect, seconds * 20, amplifier));
        }

        static boolean refuse(ServerPlayer player, String why) {
            player.displayClientMessage(Component.translatable("message.repalamod.stone." + why + ".none").withStyle(ChatFormatting.RED), true);
            return false;
        }

        /** Milliseconds left, on the item or on the player: another stone of the same kind does not help. */
        long rest(Player player, ItemStack stack) {
            return this == RANDOM ? 0 : RealRest.left(player, stack, "stone_" + name(), RealRest.DAY);
        }

        /** Uses the power, unless it rests. */
        boolean start(ServerPlayer player, ItemStack stack) {
            long rest = rest(player, stack);
            if (rest > 0) {
                player.displayClientMessage(Component.translatable("message.repalamod.stone.rest", RealRest.text(rest)).withStyle(ChatFormatting.RED), true);
                return false;
            }
            if (!use(player, stack)) return false;
            if (this != RANDOM) RealRest.start(player, stack, "stone_" + name(), RealRest.DAY);
            player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
            return true;
        }

        /** Of the stack only: the tooltip has no player. */
        Component state(ItemStack stack) {
            long rest = RealRest.left(stack, "stone_" + name(), RealRest.DAY);
            return rest > 0 ? Component.translatable("tooltip.repalamod.stone.rest", RealRest.text(rest)).withStyle(ChatFormatting.RED) : Component.translatable("tooltip.repalamod.stone.ready").withStyle(ChatFormatting.GREEN);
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
        if (!power.start(serverPlayer, stack)) return InteractionResultHolder.fail(stack);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        if (power != Power.RANDOM) lines.add(power.state(stack));
    }
}
