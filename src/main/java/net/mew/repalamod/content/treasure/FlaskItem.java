package net.mew.repalamod.content.treasure;

import net.mew.repalamod.content.machine.TankBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** One bucket of any liquid, or seven doses of one potion, drunk faster than from a bottle. */
public class FlaskItem extends Item {
    public static final int CAPACITY = 1000, DOSES = 7;
    /** The size of a bottle of water. */
    private static final int BOTTLE = 250;
    private static final String POTION = "Potion", COUNT = "Doses";

    public FlaskItem(Properties properties) {
        super(properties);
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag tag) {
        return new FluidHandlerItemStack(stack, CAPACITY) {
            @Override
            public boolean canFillFluidType(FluidStack fluid) {
                return doses(container) == 0;
            }
        };
    }

    public static FluidStack fluid(ItemStack stack) {
        return stack.isEmpty() ? FluidStack.EMPTY : FluidUtil.getFluidContained(stack).orElse(FluidStack.EMPTY);
    }

    /** How much of the liquid went in, or would. */
    public static int fill(ItemStack stack, FluidStack fluid, boolean simulate) {
        return FluidUtil.getFluidHandler(stack).map(handler -> handler.fill(fluid, simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE)).orElse(0);
    }

    public static ItemStack potion(ItemStack stack) {
        return stack.hasTag() ? ItemStack.of(stack.getTag().getCompound(POTION)) : ItemStack.EMPTY;
    }

    public static int doses(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains(POTION) ? Math.min(DOSES, stack.getTag().getInt(COUNT)) : 0;
    }

    /** From 0, empty, to 6, full: the six looks of the flask. */
    public static int look(ItemStack stack) {
        return Math.max((int) Math.ceil(fluid(stack).getAmount() * 6.0D / CAPACITY), (int) Math.ceil(doses(stack) * 6.0D / DOSES));
    }

    /** Pours a bottle in: false when it is not a potion to drink, or not the one already inside. */
    public static boolean pour(ItemStack flask, ItemStack bottle) {
        if (!bottle.is(Items.POTION)) return false;
        if (PotionUtils.getPotion(bottle) == Potions.WATER && PotionUtils.getCustomEffects(bottle).isEmpty()) {
            FluidStack water = new FluidStack(Fluids.WATER, BOTTLE);
            return fill(flask, water, true) == BOTTLE && fill(flask, water, false) == BOTTLE;
        }
        int doses = doses(flask);
        if (PotionUtils.getMobEffects(bottle).isEmpty() || doses >= DOSES || !fluid(flask).isEmpty() || doses > 0 && !ItemStack.isSameItemSameTags(potion(flask), bottle)) return false;
        flask.getOrCreateTag().put(POTION, bottle.copyWithCount(1).save(new CompoundTag()));
        flask.getTag().putInt(COUNT, doses + 1);
        return true;
    }

    private static void drank(ItemStack flask) {
        int left = doses(flask) - 1;
        if (left > 0) {
            flask.getTag().putInt(COUNT, left);
            return;
        }
        flask.removeTagKey(POTION);
        flask.removeTagKey(COUNT);
    }

    /** With a potion in the other hand it goes in; else the flask is drunk, or used as a bucket. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack flask = player.getItemInHand(hand);
        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack bottle = player.getItemInHand(otherHand);
        // before 0.21.0 it kept experience: what is left in it comes back
        if (flask.hasTag() && flask.getTag().getInt("StoredXp") > 0) {
            if (!level.isClientSide) player.giveExperiencePoints(flask.getTag().getInt("StoredXp"));
            flask.removeTagKey("StoredXp");
            return InteractionResultHolder.sidedSuccess(flask, level.isClientSide);
        }
        ItemStack one = flask.copyWithCount(1);
        if (pour(one, bottle)) {
            player.playSound(SoundEvents.BOTTLE_EMPTY, 0.8F, 1.0F);
            if (!player.getAbilities().instabuild) player.setItemInHand(otherHand, new ItemStack(Items.GLASS_BOTTLE));
            return InteractionResultHolder.sidedSuccess(exchange(player, flask, one), level.isClientSide);
        }
        if (doses(flask) > 0) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(flask);
        }
        FluidStack held = fluid(flask);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, held.isEmpty() ? ClipContext.Fluid.SOURCE_ONLY : ClipContext.Fluid.NONE);
        if (hit.getType() != HitResult.Type.BLOCK) return InteractionResultHolder.pass(flask);
        BlockPos pos = held.isEmpty() ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.getDirection(), flask)) return InteractionResultHolder.fail(flask);
        FluidActionResult result = held.isEmpty() ? FluidUtil.tryPickUpFluid(flask, player, level, pos, hit.getDirection())
                : held.getAmount() < CAPACITY ? FluidActionResult.FAILURE : FluidUtil.tryPlaceFluid(player, level, hand, pos, flask, held);
        if (!result.isSuccess()) return InteractionResultHolder.pass(flask);
        player.awardStat(Stats.ITEM_USED.get(this));
        // like a bucket, a full flask stays full in creative mode
        return InteractionResultHolder.sidedSuccess(!held.isEmpty() && player.getAbilities().instabuild ? flask : exchange(player, flask, result.getResult()), level.isClientSide);
    }

    /** One flask of the stack became another: what the hand holds now. */
    public static ItemStack exchange(Player player, ItemStack flasks, ItemStack one) {
        if (flasks.getCount() == 1) return one;
        flasks.shrink(1);
        if (!player.getInventory().add(one)) player.drop(one, false);
        return flasks;
    }

    /** In the inventory, a right click with a potion pours it in. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack flask, ItemStack bottle, Slot slot, ClickAction action, Player player, SlotAccess cursor) {
        // a stack has to be split first
        if (action != ClickAction.SECONDARY || flask.getCount() > 1 || !slot.allowModification(player) || !pour(flask, bottle)) return false;
        player.playSound(SoundEvents.BOTTLE_EMPTY, 0.8F, 1.0F);
        bottle.shrink(1);
        ItemStack empty = new ItemStack(Items.GLASS_BOTTLE);
        if (bottle.isEmpty()) cursor.set(empty);
        else if (!player.level().isClientSide) ItemHandlerHelper.giveItemToPlayer(player, empty);
        return true;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack flask, Level level, LivingEntity drinker) {
        if (doses(flask) == 0) return flask;
        Player player = drinker instanceof Player found ? found : null;
        if (player instanceof ServerPlayer worker) CriteriaTriggers.CONSUME_ITEM.trigger(worker, flask);
        if (!level.isClientSide) for (MobEffectInstance effect : PotionUtils.getMobEffects(potion(flask))) {
            if (effect.getEffect().isInstantenous()) effect.getEffect().applyInstantenousEffect(player, player, drinker, effect.getAmplifier(), 1.0D);
            else drinker.addEffect(new MobEffectInstance(effect));
        }
        if (player != null) player.awardStat(Stats.ITEM_USED.get(this));
        drinker.gameEvent(GameEvent.DRINK);
        if (player != null && player.getAbilities().instabuild) return flask;
        ItemStack one = flask.copyWithCount(1);
        drank(one);
        if (player != null) return exchange(player, flask, one);
        if (flask.getCount() == 1) return one;
        flask.shrink(1);
        return flask;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 16;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        FluidStack fluid = fluid(stack);
        if (!fluid.isEmpty()) lines.add(Component.translatable("message.repalamod.tank", fluid.getDisplayName(), TankBlock.amount(fluid.getAmount()), 1).withStyle(ChatFormatting.AQUA));
        int doses = doses(stack);
        if (doses == 0) return;
        ItemStack potion = potion(stack);
        lines.add(Component.translatable("tooltip.repalamod.flask", potion.getHoverName(), doses, DOSES).withStyle(ChatFormatting.LIGHT_PURPLE));
        PotionUtils.addPotionTooltip(potion, lines, 1.0F);
    }
}
