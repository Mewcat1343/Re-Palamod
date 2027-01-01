package net.mew.repalamod.content.gadget;

import net.mew.repalamod.content.mount.MountEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.Tags;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Held in the other hand when the capture sword kills, it keeps the creature, puts it down elsewhere, then breaks. Refuses bosses, players, the pets of others and riders. */
public class CaptureStoneItem extends Item {
    private static final String CAPTIVE = "Captive";

    public CaptureStoneItem(Properties properties) {
        super(properties);
    }

    public static boolean holds(ItemStack stack) {
        return stack.getTagElement(CAPTIVE) != null;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return holds(stack);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        return target instanceof MountEntity mount && !holds(stack) ? mount.capture(player, stack) : InteractionResult.PASS;
    }

    /** Puts a creature that was just beaten in the stone of the other hand. False if it cannot be taken. */
    static boolean take(ItemStack stack, Player player, Mob mob) {
        if (holds(stack) || mob instanceof MountEntity || mob.getType().is(Tags.EntityTypes.BOSSES) || mob.isPassenger() || mob.isVehicle()) return false;
        if (mob instanceof OwnableEntity pet && pet.getOwnerUUID() != null && !pet.getOwnerUUID().equals(player.getUUID())) return false;
        mob.dropLeash(true, true);
        // it comes back alive and whole
        mob.setHealth(mob.getMaxHealth());
        mob.clearFire();
        CompoundTag captive = new CompoundTag();
        if (!mob.save(captive)) return false;
        captive.remove(Entity.UUID_TAG);
        mob.discard();
        ItemStack full = stack.copyWithCount(1);
        full.addTagElement(CAPTIVE, captive);
        stack.shrink(1);
        if (stack.isEmpty()) player.setItemInHand(InteractionHand.OFF_HAND, full);
        else if (!player.getInventory().add(full)) player.drop(full, false);
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, 1.0F, 0.8F);
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (!holds(stack)) return InteractionResult.PASS;
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        if (context.getPlayer() != null && !context.getPlayer().mayUseItemAt(pos, context.getClickedFace(), stack)) return InteractionResult.FAIL;
        Entity freed = EntityType.loadEntityRecursive(stack.getTagElement(CAPTIVE), level, entity -> {
            entity.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, context.getRotation(), 0.0F);
            return entity;
        });
        if (freed == null || !level.noCollision(freed) || !level.tryAddFreshEntityWithPassengers(freed)) return InteractionResult.FAIL;
        stack.shrink(1);
        level.playSound(null, pos, SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, 1.0F, 1.3F);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        Component captive = holds(stack) ? EntityType.by(stack.getTagElement(CAPTIVE)).map(EntityType::getDescription).orElse(null) : null;
        if (captive != null) lines.add(Component.translatable("tooltip.repalamod.captive", captive).withStyle(ChatFormatting.GRAY));
    }
}
