package net.mew.repalamod.content.lucky;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.bedrock.BedrockContent;
import net.mew.repalamod.content.explosive.DynamiteEntity;
import net.mew.repalamod.content.job.Job;
import net.mew.repalamod.content.job.Jobs;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SpawnerBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.function.Supplier;

import static net.mew.repalamod.content.lucky.LuckyEffects.name;
import static net.mew.repalamod.content.lucky.LuckyEffects.stack;

/** The events of Paladium that need more than the bricks of LuckyEffects. */
final class LuckyScenes {
    private LuckyScenes() {}

    private static BlockState block(String name) {
        Block block = ForgeRegistries.BLOCKS.getValue(name(name));
        if (block == null || block == Blocks.AIR) throw new IllegalArgumentException("No block " + name);
        return block.defaultBlockState();
    }

    private static boolean here(LuckyEffects.Scene scene) {
        return scene.player().isAlive() && !scene.player().hasDisconnected() && scene.player().level() == scene.level();
    }

    static LuckyEffects later(int ticks, LuckyEffects effect) {
        return scene -> RepalamodMod.queueServerWork(ticks, () -> {
            if (here(scene)) effect.run(scene);
        });
    }

    static LuckyEffects tell(String key, Object... args) {
        return scene -> scene.player().sendSystemMessage(Component.translatable("lucky.repalamod.say." + key, args));
    }

    /** An effect of the mod: known only once the game has loaded. */
    static LuckyEffects effect(Supplier<MobEffect> effect, int seconds) {
        return scene -> scene.player().addEffect(new MobEffectInstance(effect.get(), seconds * 20));
    }

    static LuckyEffects put(String block) {
        return scene -> scene.put(scene.pos(), block(block));
    }

    static LuckyEffects some(String item, int least, int most) {
        LuckyEvents.MENTIONED.add(item + "*" + least);
        return scene -> {
            int left = Mth.nextInt(scene.random(), least, most);
            for (ItemStack each = stack(item); left > 0; left -= each.getMaxStackSize()) scene.give(each.copyWithCount(Math.min(left, each.getMaxStackSize())));
        };
    }

    /** An empty box around the player, two or more blocks away from the middle. {@code inside} may be null. */
    static LuckyEffects shell(String wall, int radius, String inside) {
        return scene -> {
            BlockPos middle = scene.feet().above(radius - 1);
            for (BlockPos at : BlockPos.betweenClosed(middle.offset(-radius, -radius, -radius), middle.offset(radius, radius, radius))) {
                boolean edge = Math.max(Math.abs(at.getX() - middle.getX()), Math.max(Math.abs(at.getY() - middle.getY()), Math.abs(at.getZ() - middle.getZ()))) == radius;
                if (edge) scene.put(at.immutable(), block(wall));
                else if (inside != null) scene.put(at.immutable(), block(inside));
            }
        };
    }

    /** A box of glass in the sky, with the player in it. */
    static LuckyEffects skyBox(String wall) {
        return scene -> {
            BlockPos floor = scene.feet().atY(Math.min(249, scene.level().getMaxBuildHeight() - 8));
            for (BlockPos at : BlockPos.betweenClosed(floor.offset(-3, 0, -3), floor.offset(3, 5, 3))) {
                boolean edge = Math.abs(at.getX() - floor.getX()) == 3 || Math.abs(at.getZ() - floor.getZ()) == 3 || at.getY() == floor.getY() || at.getY() == floor.getY() + 5;
                if (edge) scene.put(at.immutable(), block(wall));
            }
            scene.player().teleportTo(floor.getX() + 0.5D, floor.getY() + 1, floor.getZ() + 0.5D);
        };
    }

    /** Three by three. */
    static LuckyEffects square(String block) {
        return scene -> BlockPos.betweenClosed(scene.pos().offset(-1, 0, -1), scene.pos().offset(1, 0, 1)).forEach(at -> scene.put(at.immutable(), block(block)));
    }

    /** Only in the eyes of the player: for eight seconds, or until they touch it. */
    static LuckyEffects mirage(String block) {
        return scene -> {
            List<BlockPos> all = BlockPos.betweenClosedStream(scene.pos().offset(-1, 0, -1), scene.pos().offset(1, 2, 1)).map(BlockPos::immutable).filter(at -> scene.level().getBlockState(at).isAir()).toList();
            for (BlockPos at : all) scene.player().connection.send(new ClientboundBlockUpdatePacket(at, block(block)));
            RepalamodMod.queueServerWork(150, () -> {
                if (here(scene)) for (BlockPos at : all) scene.player().connection.send(new ClientboundBlockUpdatePacket(scene.level(), at));
            });
        };
    }

    static LuckyEffects treasure(String chest, String item, int stacks) {
        LuckyEvents.MENTIONED.add(item);
        return scene -> {
            scene.put(scene.pos(), block(chest));
            if (!(scene.level().getBlockEntity(scene.pos()) instanceof Container container)) return;
            ItemStack each = BedrockContent.of(stack(item));
            for (int i = 0; i < Math.min(stacks, container.getContainerSize()); i++) container.setItem(i, each.copyWithCount(each.getMaxStackSize()));
        };
    }

    static LuckyEffects spawner(String... creatures) {
        return scene -> {
            scene.put(scene.pos(), Blocks.SPAWNER.defaultBlockState());
            if (scene.level().getBlockState(scene.pos()).getBlock() instanceof SpawnerBlock && scene.level().getBlockEntity(scene.pos()) instanceof SpawnerBlockEntity spawner)
                spawner.setEntityId(ForgeRegistries.ENTITY_TYPES.getValue(name("minecraft:" + creatures[scene.random().nextInt(creatures.length)])), scene.random());
        };
    }

    /** Creatures written as with the command summon. They are not told to attack. */
    static LuckyEffects tagged(String type, int count, String name, String nbt) {
        return scene -> {
            for (int i = 0; i < count; i++) {
                Entity entity = ForgeRegistries.ENTITY_TYPES.getValue(name(type)).spawn(scene.level(), scene.pos().offset(scene.random().nextInt(5) - 2, 0, scene.random().nextInt(5) - 2), MobSpawnType.TRIGGERED);
                if (entity == null) continue;
                try {
                    CompoundTag all = entity.saveWithoutId(new CompoundTag());
                    entity.load(all.merge(TagParser.parseTag(nbt)));
                } catch (com.mojang.brigadier.exceptions.CommandSyntaxException wrong) {
                    throw new IllegalArgumentException(nbt, wrong);
                }
                if (!name.isEmpty()) entity.setCustomName(Component.literal(name));
            }
        };
    }

    /** Falls lit from above. */
    static LuckyEffects dynamite(String item, double range) {
        return scene -> {
            DynamiteEntity thrown = new DynamiteEntity(scene.level(), scene.player(), stack(item));
            thrown.setPos(scene.pos().getX() + 0.5D + (scene.random().nextDouble() * 2 - 1) * range, scene.pos().getY() + 8, scene.pos().getZ() + 0.5D + (scene.random().nextDouble() * 2 - 1) * range);
            scene.level().addFreshEntity(thrown);
        };
    }

    static LuckyEffects fireballs() {
        return scene -> {
            for (Vec3 way : List.of(new Vec3(1, 0, 0), new Vec3(-1, 0, 0), new Vec3(0, 0, 1), new Vec3(0, 0, -1))) {
                LargeFireball ball = new LargeFireball(scene.level(), scene.player(), way.x, way.y, way.z, 3);
                ball.setPos(scene.pos().getCenter().add(way));
                scene.level().addFreshEntity(ball);
            }
        };
    }

    static LuckyEffects stalactites() {
        return scene -> {
            BlockPos over = scene.feet().offset(scene.random().nextInt(5) - 2, 12, scene.random().nextInt(5) - 2);
            for (int i = 2; i <= 12; i++) if (!scene.level().getBlockState(over.atY(scene.feet().getY() + i)).isAir()) return;
            FallingBlockEntity stone = FallingBlockEntity.fall(scene.level(), over, Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(net.minecraft.world.level.block.PointedDripstoneBlock.TIP_DIRECTION, net.minecraft.core.Direction.DOWN));
            stone.setHurtsEntities(0.5F, 6);
            stone.disableDrop();
        };
    }

    /** Ten seconds on its back, then no more pig. */
    static LuckyEffects rodeo() {
        return scene -> {
            Entity pig = EntityType.PIG.spawn(scene.level(), scene.feet(), MobSpawnType.TRIGGERED);
            if (pig == null) return;
            scene.player().startRiding(pig, true);
            RepalamodMod.queueServerWork(200, () -> {
                if (!pig.isAlive()) return;
                pig.discard();
                pig.level().explode(pig, pig.getX(), pig.getY(), pig.getZ(), 5.0F, Level.ExplosionInteraction.MOB);
            });
        };
    }

    /** Levels of a job by chance, or of all of them. Experience when the world has no jobs. */
    static LuckyEffects jobLevel(int levels, boolean all) {
        return scene -> {
            if (!net.mew.repalamod.profile.Profiles.server().is(net.mew.repalamod.profile.Toggle.JOBS)) {
                scene.player().giveExperienceLevels(levels * (all ? 40 : 10));
                return;
            }
            for (Job job : all ? List.of(Job.values()) : List.of(Job.values()[scene.random().nextInt(Job.values().length)])) Jobs.addLevels(scene.player(), job, levels);
        };
    }

    static LuckyEffects moneyPart(double part) {
        return scene -> {
            net.mew.repalamod.content.economy.Economy economy = net.mew.repalamod.content.economy.Economy.of(scene.level().getServer());
            LuckyEffects.money((long) (economy.money(scene.player()) * part) + (part > 0 ? 100 : 0)).run(scene);
        };
    }

    static LuckyEffects lighterEnderChest() {
        return scene -> {
            Container chest = scene.player().getEnderChestInventory();
            List<Integer> full = java.util.stream.IntStream.range(0, chest.getContainerSize()).filter(slot -> !chest.getItem(slot).isEmpty()).boxed().toList();
            if (!full.isEmpty()) chest.setItem(full.get(scene.random().nextInt(full.size())), ItemStack.EMPTY);
            tell("ender_chest").run(scene);
        };
    }

    /** One use left on every piece worn. */
    static LuckyEffects wornArmor() {
        return scene -> {
            for (ItemStack piece : scene.player().getArmorSlots()) if (piece.isDamageableItem()) piece.setDamageValue(piece.getMaxDamage() - 1);
        };
    }

    /** What is worn goes to the inventory, or to the ground. */
    static LuckyEffects undress() {
        return scene -> {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack worn = scene.player().getItemBySlot(slot);
                if (!slot.isArmor() || worn.isEmpty() || EnchantmentHelper.hasBindingCurse(worn)) continue;
                scene.player().setItemSlot(slot, ItemStack.EMPTY);
                scene.give(worn);
            }
        };
    }

    static LuckyEffects worn(String... tools) {
        return scene -> {
            for (String tool : tools) {
                ItemStack stack = stack(tool);
                stack.setDamageValue(stack.getMaxDamage() - 1);
                scene.give(stack);
            }
        };
    }

    static LuckyEffects enchanted(int level, String... items) {
        java.util.Collections.addAll(LuckyEvents.MENTIONED, items);
        return scene -> {
            for (String each : items) scene.give(EnchantmentHelper.enchantItem(scene.random(), stack(each), level, false));
        };
    }

    /** Everyone reads where the player is. */
    static LuckyEffects betray() {
        return scene -> {
            BlockPos at = scene.feet();
            scene.level().getServer().getPlayerList().broadcastSystemMessage(Component.translatable("lucky.repalamod.say.filmed", scene.player().getDisplayName(), at.getX(), at.getY(), at.getZ()), false);
        };
    }

    /** Another player comes for half a minute, then goes back where they were. */
    static LuckyEffects visitor() {
        return scene -> {
            List<ServerPlayer> others = scene.level().getServer().getPlayerList().getPlayers().stream().filter(each -> each != scene.player() && each.isAlive() && !each.isSpectator()).toList();
            if (others.isEmpty()) {
                tell("alone").run(scene);
                return;
            }
            ServerPlayer guest = others.get(scene.random().nextInt(others.size()));
            guest.sendSystemMessage(Component.translatable("lucky.repalamod.say.visit", scene.player().getDisplayName()));
            RepalamodMod.queueServerWork(100, () -> {
                if (!here(scene) || guest.hasDisconnected() || !guest.isAlive()) return;
                ServerLevel level = guest.serverLevel();
                Vec3 from = guest.position();
                guest.teleportTo(scene.level(), scene.player().getX(), scene.player().getY(), scene.player().getZ(), guest.getYRot(), guest.getXRot());
                RepalamodMod.queueServerWork(600, () -> {
                    if (!guest.hasDisconnected() && guest.isAlive()) guest.teleportTo(level, from.x, from.y, from.z, guest.getYRot(), guest.getXRot());
                });
            });
        };
    }

    /** Spits metal for ten seconds. */
    static LuckyEffects wishingWell() {
        return scene -> {
            Vec3 at = scene.pos().getCenter().add(0, 1, 0);
            for (int i = 1; i <= 20; i++) {
                List<ItemStack> metal = i <= 5 ? List.of(stack("titane_ingot*2"), stack("paladium_ingot")) : List.of(stack("amethyst_ingot"));
                RepalamodMod.queueServerWork(i <= 5 ? i * 20 : 100 + (i - 5) * 7, () -> {
                    for (ItemStack each : metal) Block.popResource(scene.level(), BlockPos.containing(at), each);
                    scene.level().sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANTED_HIT, at.x, at.y, at.z, 30, 0.2, 0.2, 0.2, 0.05);
                });
            }
        };
    }

    /** One in two is good. */
    static LuckyEffects doubtfulPotion() {
        return scene -> {
            ItemStack potion = PotionUtils.setPotion(new ItemStack(Items.POTION), net.minecraft.world.item.alchemy.Potions.WATER);
            List<MobEffectInstance> inside = scene.random().nextBoolean()
                    ? List.of(new MobEffectInstance(MobEffects.REGENERATION, 600, 1), new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 1), new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 1))
                    : List.of(new MobEffectInstance(MobEffects.POISON, 300, 1), new MobEffectInstance(MobEffects.CONFUSION, 600), new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 1));
            PotionUtils.setCustomEffects(potion, inside);
            potion.getOrCreateTag().putInt("HideFlags", ItemStack.TooltipPart.ADDITIONAL.getMask());
            potion.setHoverName(Component.translatable("lucky.repalamod.findium.ne_bois_pas_ca").withStyle(net.minecraft.ChatFormatting.RED));
            scene.give(potion);
        };
    }

    /** A little of every potion. */
    static LuckyEffects everyPotion(int seconds) {
        return scene -> {
            for (MobEffect effect : List.of(MobEffects.MOVEMENT_SPEED, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.DIG_SPEED, MobEffects.DIG_SLOWDOWN, MobEffects.DAMAGE_BOOST, MobEffects.JUMP, MobEffects.CONFUSION, MobEffects.REGENERATION, MobEffects.DAMAGE_RESISTANCE,
                    MobEffects.FIRE_RESISTANCE, MobEffects.WATER_BREATHING, MobEffects.INVISIBILITY, MobEffects.BLINDNESS, MobEffects.NIGHT_VISION, MobEffects.HUNGER, MobEffects.WEAKNESS, MobEffects.POISON))
                scene.player().addEffect(new MobEffectInstance(effect, seconds * 20));
        };
    }

    static LuckyEffects book(String page) {
        return scene -> {
            ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
            ListTag pages = new ListTag();
            pages.add(StringTag.valueOf(Component.Serializer.toJson(Component.translatable("lucky.repalamod.say." + page))));
            book.addTagElement("pages", pages);
            book.addTagElement("title", StringTag.valueOf("Fuze"));
            book.addTagElement("author", StringTag.valueOf("FuzeIII"));
            scene.give(book);
        };
    }

    static LuckyEffects captured(String creature) {
        LuckyEvents.MENTIONED.add("capture_stone");
        return scene -> {
            ItemStack stone = stack("capture_stone");
            CompoundTag captive = new CompoundTag();
            captive.putString("id", creature);
            stone.addTagElement("Captive", captive);
            scene.give(stone);
        };
    }

    static LuckyEffects fakeMoney() {
        return scene -> scene.give(new ItemStack(Items.PAPER, 5).setHoverName(Component.translatable("lucky.repalamod.say.fake_money").withStyle(net.minecraft.ChatFormatting.GREEN)));
    }
}
