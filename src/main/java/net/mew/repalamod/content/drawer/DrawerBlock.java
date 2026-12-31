package net.mew.repalamod.content.drawer;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.block.FacingBlock;
import net.mew.repalamod.content.faction.FactionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Right-click on the front puts the held stack, twice in a row everything alike. Left-click takes a stack, or a single
 * item while sneaking. It keeps what it holds when it is broken.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public class DrawerBlock extends FacingBlock implements EntityBlock {
    private static final int TWICE = 10;

    private record Click(BlockPos pos, long time) {}

    private static final Map<UUID, Click> LAST = new HashMap<>();

    public DrawerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        boolean upgrade = held.getItem() instanceof DrawerUpgradeItem;
        if (hand != InteractionHand.MAIN_HAND || hit.getDirection() != state.getValue(FACING) && !upgrade && !(player.isShiftKeyDown() && held.isEmpty())) return InteractionResult.PASS;
        if (level.isClientSide || !(level.getBlockEntity(pos) instanceof DrawerEntity drawer)) return InteractionResult.sidedSuccess(level.isClientSide);
        if (upgrade) {
            if (!drawer.addUpgrade(held)) {
                player.displayClientMessage(Component.translatable("message.repalamod.drawer.full").withStyle(ChatFormatting.RED), true);
                return InteractionResult.CONSUME;
            }
            if (!player.getAbilities().instabuild) held.shrink(1);
            level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.6F, 1.3F);
        } else if (player.isShiftKeyDown() && held.isEmpty()) {
            ItemStack removed = drawer.removeUpgrade();
            if (removed.isEmpty() && !drawer.upgrades().isEmpty()) player.displayClientMessage(Component.translatable("message.repalamod.drawer.needed").withStyle(ChatFormatting.RED), true);
            ItemHandlerHelper.giveItemToPlayer(player, removed);
        } else {
            Click last = LAST.get(player.getUUID());
            boolean twice = last != null && last.pos.equals(pos) && level.getGameTime() - last.time <= TWICE;
            LAST.put(player.getUUID(), new Click(pos, level.getGameTime()));
            int before = drawer.count();
            if (!held.isEmpty()) player.setItemInHand(hand, drawer.put(held, false));
            if (twice && drawer.count() > 0) {
                for (int i = 0; i < player.getInventory().items.size(); i++) {
                    ItemStack stack = player.getInventory().getItem(i);
                    if (ItemHandlerHelper.canItemStacksStack(stack, drawer.kind())) player.getInventory().setItem(i, drawer.put(stack, false));
                }
            }
            if (drawer.count() > before) level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.7F, 0.9F);
            else if (drawer.count() > 0) player.displayClientMessage(Component.translatable("message.repalamod.drawer.content", drawer.count(), drawer.room(), drawer.kind().getHoverName()), true);
        }
        return InteractionResult.CONSUME;
    }

    /** After the protections of the land: only what is allowed comes here. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHit(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        BlockState state = level.getBlockState(event.getPos());
        if (!(state.getBlock() instanceof DrawerBlock) || event.getFace() != state.getValue(FACING) || player.isSpectator()) return;
        // a creative hand would break it at once
        if (player.isCreative()) event.setCanceled(true);
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START || !(player instanceof ServerPlayer)) return;
        if (!level.mayInteract(player, event.getPos()) || FactionEvents.refuses(player, level, event.getPos(), false) || !(level.getBlockEntity(event.getPos()) instanceof DrawerEntity drawer)) return;
        ItemStack taken = drawer.take(player.isShiftKeyDown() ? 1 : 64, false);
        if (taken.isEmpty()) return;
        ItemHandlerHelper.giveItemToPlayer(player, taken);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DrawerEntity(pos, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof DrawerEntity drawer ? drawer.signal() : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getTagElement("BlockEntityTag");
        if (tag != null && tag.contains("Kind", Tag.TAG_COMPOUND)) {
            tooltip.add(Component.translatable("tooltip.repalamod.drawer.holds", tag.getInt("Count"), ItemStack.of(tag.getCompound("Kind")).getHoverName()).withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("tooltip.repalamod.drawer", DrawerEntity.BASE).withStyle(ChatFormatting.GRAY));
    }
}
