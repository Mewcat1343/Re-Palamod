package net.mew.repalamod.content.gadget;

import net.mew.repalamod.content.faction.FactionEvents;
import net.mew.repalamod.RepalamodMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What the {@link GadgetItem}s do. */
public final class Gadgets {
    private static final int FINDER_CHUNKS = 3;
    private static final double THROW_RANGE = 24.0D;

    private Gadgets() {}

    public static boolean openEnderChest(ServerPlayer player, ItemStack stack) {
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> ChestMenu.threeRows(id, inventory, owner.getEnderChestInventory()), stack.getHoverName()));
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENDER_CHEST_OPEN, SoundSource.PLAYERS, 0.5F, 1.0F);
        return true;
    }

    /** Looks in the loaded chunks around, and only tells how far and how deep the nearest spawner is. */
    public static boolean findSpawner(ServerPlayer player, ItemStack stack) {
        BlockPos nearest = nearestSpawner(player.serverLevel(), player.blockPosition());
        player.displayClientMessage(nearest == null ? Component.translatable("message.repalamod.spawner_finder.none")
                : Component.translatable("message.repalamod.spawner_finder", (int) Math.sqrt(nearest.distSqr(player.blockPosition())), nearest.getY()), true);
        return true;
    }

    public static BlockPos nearestSpawner(ServerLevel level, BlockPos from) {
        BlockPos nearest = null;
        for (int x = -FINDER_CHUNKS; x <= FINDER_CHUNKS; x++) {
            for (int z = -FINDER_CHUNKS; z <= FINDER_CHUNKS; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow((from.getX() >> 4) + x, (from.getZ() >> 4) + z);
                if (chunk == null) continue;
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (!(entity instanceof SpawnerBlockEntity)) continue;
                    if (nearest == null || entity.getBlockPos().distSqr(from) < nearest.distSqr(from)) nearest = entity.getBlockPos();
                }
            }
        }
        return nearest;
    }

    public static boolean openGift(ServerPlayer player, ItemStack stack) {
        return open(player, "gameplay/gift");
    }

    /** Low gravity for a while. */
    public static boolean feelTheMoon(ServerPlayer player, ItemStack stack) {
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 900));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP, 900, 2));
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.6F);
        return true;
    }

    /** Rolls a loot table straight into the inventory. */
    public static boolean open(ServerPlayer player, String table) {
        LootParams params = new LootParams.Builder(player.serverLevel()).withParameter(LootContextParams.ORIGIN, player.position())
                .withLuck(player.getLuck()).create(LootContextParamSets.CHEST);
        player.server.getLootData().getLootTable(RepalamodMod.id(table)).getRandomItems(params, item -> {
            if (!player.getInventory().add(item)) player.drop(item, false);
        });
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.5F);
        return true;
    }

    public static boolean lightning(ServerPlayer player, ItemStack stack) {
        BlockHitResult hit = aim(player);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(player.level());
        if (hit.getType() != HitResult.Type.BLOCK || bolt == null || !FactionEvents.mayBuild(player, player.level(), hit.getBlockPos())) return false;
        bolt.moveTo(hit.getLocation());
        bolt.setCause(player);
        player.level().addFreshEntity(bolt);
        return true;
    }

    public static boolean corrupt(ServerPlayer player, ItemStack stack) {
        return splash(player, new MobEffectInstance(MobEffects.WITHER, 120, 1));
    }

    public static boolean freeze(ServerPlayer player, ItemStack stack) {
        return splash(player, new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 4));
    }

    private static boolean splash(ServerPlayer player, MobEffectInstance effect) {
        Vec3 place = aim(player).getLocation();
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(place, 8.0D, 6.0D, 8.0D))) {
            if (target != player && (!(target instanceof ServerPlayer other) || player.canHarmPlayer(other))) target.addEffect(new MobEffectInstance(effect), player);
        }
        player.level().levelEvent(2002, BlockPos.containing(place), 0x5A1E78);
        return true;
    }

    private static BlockHitResult aim(ServerPlayer player) {
        Vec3 eyes = player.getEyePosition();
        return player.level().clip(new ClipContext(eyes, eyes.add(player.getLookAngle().scale(THROW_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }
}
