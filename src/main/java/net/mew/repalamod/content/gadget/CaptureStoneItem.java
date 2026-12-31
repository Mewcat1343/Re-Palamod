package net.mew.repalamod.content.gadget;

import net.mew.repalamod.content.mount.MountEntity;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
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

/** Takes one creature away and puts it down elsewhere, then breaks. Refuses bosses, players, the pets of others and riders. */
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
        if (target instanceof MountEntity mount && !holds(stack)) return mount.capture(player, stack);
        if (holds(stack) || !(target instanceof Mob mob) || !mob.isAlive() || !Profiles.of(player.level()).is(Toggle.GADGETS)) return InteractionResult.PASS;
        if (mob.getType().is(Tags.EntityTypes.BOSSES) || mob.isPassenger() || mob.isVehicle()) return InteractionResult.PASS;
        if (mob instanceof OwnableEntity pet && pet.getOwnerUUID() != null && !pet.getOwnerUUID().equals(player.getUUID())) return InteractionResult.PASS;
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        mob.dropLeash(true, true);
        CompoundTag captive = new CompoundTag();
        if (!mob.save(captive)) return InteractionResult.PASS;
        captive.remove(Entity.UUID_TAG);
        mob.discard();
        if (stack.getCount() == 1) {
            stack.addTagElement(CAPTIVE, captive); // same stack: the game empties the hand of a stack used up here
        } else {
            ItemStack full = stack.split(1);
            full.addTagElement(CAPTIVE, captive);
            if (!player.getInventory().add(full)) player.drop(full, false);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, 1.0F, 0.8F);
        return InteractionResult.CONSUME;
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
