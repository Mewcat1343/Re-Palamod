package net.mew.repalamod.content.lucky;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.bedrock.BedrockContent;
import net.mew.repalamod.content.corruption.CorruptedContent;
import net.mew.repalamod.content.economy.Economy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * What the events are made of. Items, blocks and creatures are written by name, those of the mod without its name, and
 * a number of items after a star: {@code "paladium_ingot*3"}.
 */
@FunctionalInterface
public interface LuckyEffects {
    /** {@code rewards} is the loot table of the block that was opened. */
    record Scene(ServerLevel level, ServerPlayer player, BlockPos pos, ResourceLocation rewards) {
        public RandomSource random() {
            return level.random;
        }

        /** Never in the place of something: what players have built stays. */
        public void put(BlockPos at, BlockState state) {
            if (level.isInWorldBounds(at) && level.getBlockState(at).canBeReplaced() && level.mayInteract(player, at)) level.setBlockAndUpdate(at, state);
        }

        void give(ItemStack stack) {
            ItemStack allowed = BedrockContent.of(stack);
            if (!allowed.isEmpty() && !player.getInventory().add(allowed)) player.drop(allowed, false);
        }

        /** Even what the world does not have. */
        void bring(ItemStack stack) {
            if (!player.getInventory().add(stack)) player.drop(stack, false);
        }

        BlockPos feet() {
            return player.blockPosition();
        }
    }

    void run(Scene scene);

    default LuckyEffects and(LuckyEffects next) {
        return scene -> {
            run(scene);
            next.run(scene);
        };
    }

    // --- Names -------------------------------------------------------------------------------------------------------

    static ResourceLocation name(String name) {
        return name.indexOf(':') < 0 ? RepalamodMod.id(name) : new ResourceLocation(name);
    }

    static ItemStack stack(String text) {
        int star = text.indexOf('*');
        Item item = ForgeRegistries.ITEMS.getValue(name(star < 0 ? text : text.substring(0, star)));
        if (item == null || item == Items.AIR) throw new IllegalArgumentException("No item " + text);
        return new ItemStack(item, star < 0 ? 1 : Integer.parseInt(text.substring(star + 1)));
    }

    private static BlockState block(String name) {
        Block block = ForgeRegistries.BLOCKS.getValue(name(name));
        if (block == null || block == Blocks.AIR) throw new IllegalArgumentException("No block " + name);
        return block.defaultBlockState();
    }

    private static EntityType<?> type(String name) {
        ResourceLocation id = new ResourceLocation(name);
        if (!ForgeRegistries.ENTITY_TYPES.containsKey(id)) throw new IllegalArgumentException("No creature " + name);
        return ForgeRegistries.ENTITY_TYPES.getValue(id);
    }

    // --- Gifts -------------------------------------------------------------------------------------------------------

    static LuckyEffects give(String... stacks) {
        Collections.addAll(LuckyEvents.MENTIONED, stacks);
        return scene -> {
            for (String each : stacks) scene.give(stack(each));
        };
    }

    /** Anything of the corruption, its block included, even in a world where the event sleeps. */
    static LuckyEffects corruption() {
        return scene -> scene.bring(CorruptedContent.prize(scene.random()));
    }

    static LuckyEffects oneOf(String... stacks) {
        Collections.addAll(LuckyEvents.MENTIONED, stacks);
        return scene -> scene.give(stack(stacks[scene.random().nextInt(stacks.length)]));
    }

    /** A block one keeps, with the name of the event. */
    static LuckyEffects keepsake(String item) {
        return scene -> {
            ItemStack stack = stack(item);
            stack.setHoverName(Component.translatable("lucky.repalamod.findium.caillou_de_compagnie"));
            scene.give(stack);
        };
    }

    static LuckyEffects rainbowArmor() {
        return scene -> {
            for (Item piece : List.of(Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS)) {
                ItemStack stack = new ItemStack(piece);
                ((DyeableLeatherItem) piece).setColor(stack, Mth.hsvToRgb(scene.random().nextFloat(), 0.8F, 1.0F));
                scene.give(stack);
            }
        };
    }

    /** The rewards of the block itself. */
    static LuckyEffects table() {
        return scene -> LuckyDrawerBlock.reward(scene.level, scene.player, scene.pos, scene.rewards);
    }

    static LuckyEffects chest(String... stacks) {
        Collections.addAll(LuckyEvents.MENTIONED, stacks);
        return scene -> {
            scene.put(scene.pos, Blocks.CHEST.defaultBlockState());
            if (scene.level.getBlockEntity(scene.pos) instanceof ChestBlockEntity chest) {
                for (String each : stacks) {
                    int slot = scene.random().nextInt(27);
                    while (!chest.getItem(slot).isEmpty()) slot = (slot + 1) % 27;
                    chest.setItem(slot, BedrockContent.of(stack(each)));
                }
            } else for (String each : stacks) scene.give(stack(each));
        };
    }

    static LuckyEffects rain(String... stacks) {
        Collections.addAll(LuckyEvents.MENTIONED, stacks);
        return scene -> {
            for (String each : stacks) {
                ItemStack all = BedrockContent.of(stack(each));
                while (!all.isEmpty()) {
                    ItemEntity drop = new ItemEntity(scene.level, scene.pos.getX() + 0.5D + around(scene, 4), scene.pos.getY() + 5, scene.pos.getZ() + 0.5D + around(scene, 4), all.split(1));
                    drop.setDefaultPickUpDelay();
                    scene.level.addFreshEntity(drop);
                }
            }
        };
    }

    static LuckyEffects duplicate() {
        return scene -> {
            ItemStack held = scene.player.getMainHandItem();
            // one piece, and nothing that may hold other things
            if (!held.isEmpty() && held.getItem().canFitInsideContainerItems() && !held.hasTag()) scene.give(held.copyWithCount(1));
            else scene.give(new ItemStack(Items.DIAMOND));
        };
    }

    static LuckyEffects money(long amount) {
        return scene -> {
            Economy economy = Economy.of(scene.level.getServer());
            if (!Economy.on()) {
                if (amount > 0) scene.give(new ItemStack(Items.EMERALD, (int) Math.min(64, 1 + amount / 1000)));
                return;
            }
            long change = Math.max(-economy.money(scene.player), amount);
            if (change == 0 || !economy.change(scene.player, change)) return;
            scene.player.displayClientMessage(Component.literal(change > 0 ? "+" : "-").append(Economy.text(Math.abs(change))), false);
        };
    }

    static LuckyEffects xp(int levels) {
        return scene -> scene.player.giveExperienceLevels(levels);
    }

    static LuckyEffects loseXp(double part) {
        return scene -> scene.player.giveExperienceLevels(-(int) Math.ceil(scene.player.experienceLevel * part));
    }

    // --- The player --------------------------------------------------------------------------------------------------

    static LuckyEffects potion(MobEffect effect, int seconds, int level) {
        return scene -> scene.player.addEffect(new MobEffectInstance(effect, seconds * 20, level - 1));
    }

    static LuckyEffects hurtTo(float health) {
        return scene -> scene.player.setHealth(Math.min(scene.player.getHealth(), health));
    }

    static LuckyEffects kill() {
        return scene -> scene.player.kill();
    }

    static LuckyEffects burn(int seconds) {
        return scene -> scene.player.setSecondsOnFire(seconds);
    }

    static LuckyEffects hat(String item) {
        return scene -> {
            ItemStack before = scene.player.getItemBySlot(EquipmentSlot.HEAD);
            if (EnchantmentHelper.hasBindingCurse(before)) return;
            scene.player.setItemSlot(EquipmentSlot.HEAD, stack(item));
            if (!before.isEmpty()) scene.give(before);
        };
    }

    static LuckyEffects dropHand() {
        return scene -> {
            ItemStack held = scene.player.getMainHandItem();
            if (held.isEmpty()) return;
            scene.player.drop(held.copy(), true, true);
            scene.player.getInventory().setItem(scene.player.getInventory().selected, ItemStack.EMPTY);
        };
    }

    /** The items of the inventory change places: none is lost. */
    static LuckyEffects shuffle() {
        return scene -> {
            Inventory inventory = scene.player.getInventory();
            List<ItemStack> items = new ArrayList<>(inventory.items);
            for (int i = items.size() - 1; i > 0; i--) Collections.swap(items, i, scene.random().nextInt(i + 1));
            for (int i = 0; i < items.size(); i++) inventory.items.set(i, items.get(i));
            inventory.setChanged();
        };
    }

    static LuckyEffects launch(double speed) {
        return scene -> move(scene.player, new Vec3(0, speed, 0));
    }

    static LuckyEffects push(double strength) {
        return scene -> {
            double angle = scene.random().nextDouble() * Math.PI * 2;
            move(scene.player, new Vec3(Math.cos(angle) * strength, 0.4D, Math.sin(angle) * strength));
        };
    }

    private static void move(Entity entity, Vec3 speed) {
        entity.setDeltaMovement(speed);
        entity.hurtMarked = true;
    }

    /** As high as there is room for. */
    static LuckyEffects up(int blocks) {
        return scene -> {
            BlockPos from = scene.feet();
            int height = 0;
            while (height < blocks && scene.level.getBlockState(from.above(height + 2)).getCollisionShape(scene.level, from.above(height + 2)).isEmpty() && scene.level.isInWorldBounds(from.above(height + 2))) height++;
            scene.player.teleportTo(scene.player.getX(), scene.player.getY() + height, scene.player.getZ());
        };
    }

    /** Somewhere to stand, as with a chorus fruit. */
    static LuckyEffects tp(int range) {
        return scene -> {
            for (int i = 0; i < 16; i++) {
                double x = scene.player.getX() + around(scene, range), z = scene.player.getZ() + around(scene, range);
                if (!scene.level.getWorldBorder().isWithinBounds(x, z)) continue;
                int top = scene.level.dimensionType().hasCeiling() ? (int) scene.player.getY() + 8
                        : scene.level.getChunk(Mth.floor(x) >> 4, Mth.floor(z) >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z)) + 2;
                if (scene.player.randomTeleport(x, top, z, true)) return;
            }
        };
    }

    static LuckyEffects home() {
        return scene -> {
            ServerPlayer player = scene.player;
            ServerLevel level = player.server.getLevel(player.getRespawnDimension());
            BlockPos bed = player.getRespawnPosition();
            if (level == null || bed == null) {
                level = player.server.overworld();
                bed = level.getSharedSpawnPos();
            }
            BlockPos free = bed.above();
            player.teleportTo(level, free.getX() + 0.5D, free.getY(), free.getZ() + 0.5D, player.getYRot(), player.getXRot());
        };
    }

    // --- Creatures ---------------------------------------------------------------------------------------------------

    static LuckyEffects spawn(String type, int count) {
        return creatures(type, count, 3, 0, entity -> {});
    }

    static LuckyEffects above(String type, int count, int height) {
        return creatures(type, count, 4, height, entity -> {});
    }

    static LuckyEffects named(String type, int count, String name) {
        return creatures(type, count, 3, 0, entity -> entity.setCustomName(Component.literal(name)));
    }

    /** {@code armor} is the start of the names of the four pieces, or empty. */
    static LuckyEffects armed(String type, String name, String weapon, String armor) {
        return creatures(type, 1, 3, 0, entity -> {
            entity.setCustomName(Component.literal(name));
            if (!(entity instanceof Mob mob)) return;
            wear(mob, EquipmentSlot.MAINHAND, weapon);
            if (armor.isEmpty()) return;
            wear(mob, EquipmentSlot.HEAD, armor + "_helmet");
            wear(mob, EquipmentSlot.CHEST, armor + "_chestplate");
            wear(mob, EquipmentSlot.LEGS, armor + "_leggings");
            wear(mob, EquipmentSlot.FEET, armor + "_boots");
        });
    }

    private static void wear(Mob mob, EquipmentSlot slot, String item) {
        mob.setItemSlot(slot, stack(item));
        mob.setDropChance(slot, 0.0F);
    }

    private static LuckyEffects creatures(String type, int count, int range, int height, Consumer<Entity> then) {
        return scene -> {
            for (int i = 0; i < count; i++) {
                BlockPos at = scene.pos;
                for (int attempt = 0; attempt < 8; attempt++) {
                    BlockPos near = scene.pos.offset(Mth.floor(around(scene, range + 1)), height, Mth.floor(around(scene, range + 1)));
                    if (!scene.level.getBlockState(near).getCollisionShape(scene.level, near).isEmpty()) continue;
                    at = near;
                    break;
                }
                Entity entity = type(type).spawn(scene.level, at, MobSpawnType.TRIGGERED);
                if (entity == null) continue;
                if (entity instanceof NeutralMob angry && !(entity instanceof IronGolem)) {
                    angry.setTarget(scene.player);
                    angry.setPersistentAngerTarget(scene.player.getUUID());
                    angry.startPersistentAngerTimer();
                }
                then.accept(entity);
            }
        };
    }

    /** It belongs to the player at once. */
    static LuckyEffects pet(String type, int count, String name) {
        return scene -> {
            for (int i = 0; i < count; i++) {
                Entity entity = type(type).spawn(scene.level, scene.pos, MobSpawnType.TRIGGERED);
                if (entity instanceof TamableAnimal animal) animal.tame(scene.player);
                if (entity instanceof AbstractHorse horse) {
                    horse.tameWithName(scene.player);
                    if (horse.isSaddleable()) horse.equipSaddle(null);
                }
                if (entity != null && !name.isEmpty()) entity.setCustomName(Component.literal(name));
            }
        };
    }

    static LuckyEffects ride(String type) {
        return scene -> {
            Entity entity = type(type).spawn(scene.level, scene.feet(), MobSpawnType.TRIGGERED);
            if (entity != null) scene.player.startRiding(entity, true);
        };
    }

    static LuckyEffects killMonsters(int range) {
        return scene -> {
            for (LivingEntity each : monsters(scene, range)) {
                scene.level.sendParticles(ParticleTypes.EXPLOSION, each.getX(), each.getY(0.5D), each.getZ(), 1, 0, 0, 0, 0);
                each.hurt(scene.level.damageSources().playerAttack(scene.player), 100.0F);
            }
            scene.level.playSound(null, scene.pos, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 1.0F);
        };
    }

    static LuckyEffects pullMonsters(int range) {
        return scene -> {
            for (LivingEntity each : monsters(scene, range)) {
                Vec3 way = scene.player.position().subtract(each.position());
                move(each, way.normalize().scale(Math.min(2.5D, way.length() * 0.25D)).add(0, 0.4D, 0));
                if (each instanceof Mob mob) mob.setTarget(scene.player);
            }
        };
    }

    private static List<LivingEntity> monsters(Scene scene, int range) {
        return scene.level.getEntitiesOfClass(LivingEntity.class, new AABB(scene.pos).inflate(range), each -> each instanceof Enemy);
    }

    // --- Noise and sky -----------------------------------------------------------------------------------------------

    /** Keeps the blocks when the monsters may not break them. */
    static LuckyEffects boom(float power) {
        return scene -> scene.level.explode(null, scene.pos.getX() + 0.5D, scene.pos.getY() + 0.5D, scene.pos.getZ() + 0.5D, power, Level.ExplosionInteraction.MOB);
    }

    static LuckyEffects tnt(int count) {
        return scene -> {
            for (int i = 0; i < count; i++) light(scene, scene.pos.getX() + 0.5D + around(scene, count > 1 ? 2 : 0), scene.pos.getY(), scene.pos.getZ() + 0.5D + around(scene, count > 1 ? 2 : 0), 60 + scene.random().nextInt(20));
        };
    }

    static LuckyEffects rainOfTnt(int count) {
        return scene -> {
            for (int i = 0; i < count; i++) light(scene, scene.pos.getX() + 0.5D + around(scene, 12), scene.pos.getY() + 20 + scene.random().nextInt(10), scene.pos.getZ() + 0.5D + around(scene, 12), 50 + scene.random().nextInt(40));
        };
    }

    private static void light(Scene scene, double x, double y, double z, int fuse) {
        PrimedTnt tnt = new PrimedTnt(scene.level, x, y, z, null);
        tnt.setFuse(fuse);
        scene.level.addFreshEntity(tnt);
        scene.level.playSound(null, x, y, z, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    static LuckyEffects fakeTnt() {
        return scene -> {
            scene.level.playSound(null, scene.pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
            RepalamodMod.queueServerWork(60, () -> {
                scene.level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, scene.pos.getX() + 0.5D, scene.pos.getY() + 0.5D, scene.pos.getZ() + 0.5D, 1, 0, 0, 0, 0);
                scene.level.playSound(null, scene.pos, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4.0F, 1.0F);
                Block.popResource(scene.level, scene.pos, new ItemStack(Items.TNT, 3));
            });
        };
    }

    static LuckyEffects lightning(int count) {
        return repeat(count, 8, scene -> {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(scene.level);
            if (bolt == null) return;
            bolt.moveTo(scene.player.position().add(around(scene, 3), 0, around(scene, 3)));
            scene.level.addFreshEntity(bolt);
        });
    }

    static LuckyEffects fireworks(int count) {
        return repeat(count, 6, scene -> {
            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
            CompoundTag burst = new CompoundTag(), fireworks = rocket.getOrCreateTagElement("Fireworks");
            burst.putByte("Type", (byte) scene.random().nextInt(5));
            burst.putIntArray("Colors", List.of(DyeColor.values()[scene.random().nextInt(16)].getFireworkColor(), DyeColor.RED.getFireworkColor()));
            ListTag bursts = new ListTag();
            bursts.add(burst);
            fireworks.put("Explosions", bursts);
            fireworks.putByte("Flight", (byte) 1);
            scene.level.addFreshEntity(new FireworkRocketEntity(scene.level, scene.pos.getX() + 0.5D + around(scene, 4), scene.pos.getY() + 1, scene.pos.getZ() + 0.5D + around(scene, 4), rocket));
        });
    }

    static LuckyEffects scream() {
        return repeat(4, 10, scene -> scene.player.playNotifySound(SoundEvents.GHAST_SCREAM, SoundSource.HOSTILE, 1.0F, 0.6F + scene.random().nextFloat() * 0.8F));
    }

    static LuckyEffects repeat(int times, int every, LuckyEffects effect) {
        return scene -> {
            effect.run(scene);
            for (int i = 1; i < times; i++) RepalamodMod.queueServerWork(i * every, () -> {
                if (scene.player.isAlive() && !scene.player.hasDisconnected() && scene.player.level() == scene.level) effect.run(scene);
            });
        };
    }

    /** Always forward: the days are counted. */
    static LuckyEffects time(int hour) {
        return scene -> {
            ServerLevel overworld = scene.level.getServer().overworld();
            overworld.setDayTime(overworld.getDayTime() + Math.floorMod(hour - overworld.getDayTime(), 24000L));
        };
    }

    static LuckyEffects timeJump() {
        return scene -> time(scene.level.getServer().overworld().isDay() ? 13000 : 1000).run(scene);
    }

    static LuckyEffects rainWeather() {
        return scene -> scene.level.getServer().overworld().setWeatherParameters(0, 6000, true, false);
    }

    static LuckyEffects clearWeather() {
        return scene -> scene.level.getServer().overworld().setWeatherParameters(12000, 0, false, false);
    }

    static LuckyEffects storm() {
        return scene -> scene.level.getServer().overworld().setWeatherParameters(0, 6000, true, true);
    }

    // --- Blocks ------------------------------------------------------------------------------------------------------

    /** Closed around the player. */
    static LuckyEffects cage(String block) {
        return scene -> {
            BlockPos feet = scene.feet();
            scene.player.teleportTo(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
            for (BlockPos at : BlockPos.betweenClosed(feet.offset(-1, -1, -1), feet.offset(1, 2, 1))) {
                boolean inside = at.getX() == feet.getX() && at.getZ() == feet.getZ() && (at.getY() == feet.getY() || at.getY() == feet.getY() + 1);
                if (!inside) scene.put(at.immutable(), Block.updateFromNeighbourShapes(block(block), scene.level, at));
            }
        };
    }

    static LuckyEffects pillar(String block, int height, String top) {
        return scene -> {
            for (int i = 0; i < height; i++) scene.put(scene.pos.above(i), block(i == height - 1 ? top : block));
        };
    }

    /** Takes the place of the ground, but not of what holds something. */
    static LuckyEffects floor(String block, int radius) {
        return scene -> {
            for (BlockPos at : BlockPos.betweenClosed(scene.feet().offset(-radius, -1, -radius), scene.feet().offset(radius, -1, radius))) {
                BlockState state = scene.level.getBlockState(at);
                if (at.distSqr(scene.feet().below()) > radius * radius + 1 || !ground(state) || !scene.level.mayInteract(scene.player, at)) continue;
                scene.level.setBlockAndUpdate(at, block(block));
            }
        };
    }

    private static boolean ground(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER);
    }

    static LuckyEffects fire(int radius) {
        return scene -> {
            for (BlockPos at : BlockPos.betweenClosed(scene.pos.offset(-radius, -1, -radius), scene.pos.offset(radius, 1, radius))) {
                BlockState flame = BaseFireBlock.getState(scene.level, at);
                if (scene.random().nextInt(3) == 0 && scene.level.getBlockState(at).isAir() && flame.canSurvive(scene.level, at)) scene.put(at.immutable(), flame);
            }
        };
    }

    static LuckyEffects flowers(int radius) {
        return scene -> {
            List<Block> flowers = List.of(Blocks.POPPY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.LILY_OF_THE_VALLEY, Blocks.ALLIUM, Blocks.PINK_TULIP, Blocks.OXEYE_DAISY);
            for (BlockPos at : BlockPos.betweenClosed(scene.pos.offset(-radius, -2, -radius), scene.pos.offset(radius, 2, radius))) {
                BlockState flower = flowers.get(scene.random().nextInt(flowers.size())).defaultBlockState();
                if (scene.random().nextInt(3) > 0 && scene.level.getBlockState(at).isAir() && flower.canSurvive(scene.level, at)) scene.put(at.immutable(), flower);
            }
        };
    }

    /** A beacon that works: the block is under it, and iron where there are fewer than nine. */
    static LuckyEffects beacon(String block, int count) {
        return scene -> {
            int left = count;
            for (BlockPos at : List.of(BlockPos.ZERO, new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1), new BlockPos(0, 0, -1), new BlockPos(1, 0, 1), new BlockPos(-1, 0, 1), new BlockPos(1, 0, -1), new BlockPos(-1, 0, -1))) {
                scene.put(scene.pos.offset(at), left-- > 0 ? block(block) : Blocks.IRON_BLOCK.defaultBlockState());
            }
            scene.put(scene.pos.above(), Blocks.BEACON.defaultBlockState());
        };
    }

    static LuckyEffects well() {
        return scene -> {
            for (BlockPos at : BlockPos.betweenClosed(scene.pos.offset(-1, 0, -1), scene.pos.offset(1, 3, 1))) {
                int x = at.getX() - scene.pos.getX(), y = at.getY() - scene.pos.getY(), z = at.getZ() - scene.pos.getZ();
                boolean corner = x != 0 && z != 0, middle = x == 0 && z == 0;
                if (y == 0) scene.put(at.immutable(), (middle ? Blocks.WATER : Blocks.COBBLESTONE).defaultBlockState());
                else if (y == 3) scene.put(at.immutable(), Blocks.OAK_SLAB.defaultBlockState());
                else if (corner) scene.put(at.immutable(), Blocks.OAK_FENCE.defaultBlockState());
            }
        };
    }

    /** The stone around becomes ore, or the ore falls when there is no stone. */
    static LuckyEffects ores() {
        return scene -> {
            List<Block> ores = List.of(Blocks.IRON_ORE, Blocks.GOLD_ORE, Blocks.COAL_ORE, Blocks.LAPIS_ORE, Blocks.REDSTONE_ORE, Blocks.EMERALD_ORE, Blocks.DIAMOND_ORE);
            int left = 14;
            for (int i = 0; i < 200 && left > 0; i++) {
                BlockPos at = scene.pos.offset(Mth.floor(around(scene, 5)), -scene.random().nextInt(6), Mth.floor(around(scene, 5)));
                if (!scene.level.getBlockState(at).is(Tags.Blocks.STONE) || !scene.level.mayInteract(scene.player, at)) continue;
                scene.level.setBlockAndUpdate(at, ores.get(scene.random().nextInt(ores.size())).defaultBlockState());
                left--;
            }
            if (left > 7) for (Item each : List.of(Items.RAW_IRON, Items.RAW_GOLD, Items.COAL, Items.DIAMOND)) Block.popResource(scene.level, scene.pos, new ItemStack(each, each == Items.DIAMOND ? 2 : 6));
        };
    }

    static LuckyEffects anvils(int count) {
        return repeat(count, 15, scene -> {
            BlockPos over = scene.feet().above(12);
            for (int i = 2; i <= 12; i++) if (!scene.level.getBlockState(scene.feet().above(i)).isAir()) return;
            FallingBlockEntity anvil = FallingBlockEntity.fall(scene.level, over, Blocks.DAMAGED_ANVIL.defaultBlockState());
            anvil.setHurtsEntities(1.0F, 12);
            anvil.disableDrop();
        });
    }

    /** Nine by nine, three high, with the player in the middle and one way out. */
    static LuckyEffects maze() {
        return scene -> {
            boolean[][] open = new boolean[9][9];
            List<int[]> path = new ArrayList<>();
            path.add(new int[] {3, 3});
            open[3][3] = true;
            while (!path.isEmpty()) {
                int[] here = path.get(path.size() - 1);
                List<Direction> ways = new ArrayList<>();
                for (Direction way : Direction.Plane.HORIZONTAL) {
                    int x = here[0] + way.getStepX() * 2, z = here[1] + way.getStepZ() * 2;
                    if (x > 0 && x < 8 && z > 0 && z < 8 && !open[x][z]) ways.add(way);
                }
                if (ways.isEmpty()) {
                    path.remove(path.size() - 1);
                    continue;
                }
                Direction way = ways.get(scene.random().nextInt(ways.size()));
                open[here[0] + way.getStepX()][here[1] + way.getStepZ()] = true;
                int[] next = {here[0] + way.getStepX() * 2, here[1] + way.getStepZ() * 2};
                open[next[0]][next[1]] = true;
                path.add(next);
            }
            open[8][scene.random().nextInt(4) * 2 + 1] = true;
            BlockPos corner = scene.feet().offset(-3, 0, -3);
            for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) for (int y = 0; y < 3; y++) {
                if (!open[x][z]) scene.put(corner.offset(x, y, z), Blocks.STONE_BRICKS.defaultBlockState());
            }
        };
    }

    private static double around(Scene scene, double range) {
        return (scene.random().nextDouble() * 2 - 1) * range;
    }
}
