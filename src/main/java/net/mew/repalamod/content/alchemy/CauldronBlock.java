package net.mew.repalamod.content.alchemy;

import net.mew.repalamod.content.Details;
import net.mew.repalamod.content.contract.Contract;
import net.mew.repalamod.content.contract.Contracts;
import net.mew.repalamod.content.job.JobEvents;
import net.mew.repalamod.content.job.JobSources;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.content.treasure.FlaskItem;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.items.ItemHandlerHelper;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The core of the alchemy cauldron: casings on its four sides, a tank on one of them, heat under it. Flowers go in with a
 * click, an empty bottle comes out full, sneaking with an empty hand takes the last flower back.
 */
public class CauldronBlock extends Block implements EntityBlock {
    public CauldronBlock(Properties properties) {
        super(properties);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        boolean flower = Alchemy.essences().containsKey(held.getItem()), bottle = held.is(Items.GLASS_BOTTLE) || held.getItem() instanceof FlaskItem;
        if (hand != InteractionHand.MAIN_HAND || !flower && !bottle && !held.isEmpty()) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer worker) || !(level.getBlockEntity(pos) instanceof CauldronEntity cauldron)) return InteractionResult.sidedSuccess(level.isClientSide);
        if (!Profiles.of(level).is(Toggle.MACHINES)) {
            say(player, ChatFormatting.RED, "message.repalamod.disabled");
        } else if (flower) {
            if (!cauldron.add(held)) {
                say(player, ChatFormatting.RED, "message.repalamod.cauldron.full");
                return InteractionResult.CONSUME;
            }
            say(player, ChatFormatting.LIGHT_PURPLE, "message.repalamod.cauldron.added", Alchemy.essences().get(held.getItem()).effect().getDisplayName());
            if (!player.getAbilities().instabuild) held.shrink(1);
            sound(level, pos, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, 1.4F);
        } else if (bottle) {
            fill(worker, held, level, pos, cauldron);
        } else if (player.isShiftKeyDown()) {
            ItemHandlerHelper.giveItemToPlayer(player, cauldron.takeBack());
        } else {
            tell(player, cauldron);
        }
        return InteractionResult.CONSUME;
    }

    private static void fill(ServerPlayer player, ItemStack bottles, Level level, BlockPos pos, CauldronEntity cauldron) {
        long kinds = cauldron.flowers().stream().map(ItemStack::getItem).distinct().count();
        int filled = 0;
        if (bottles.getItem() instanceof FlaskItem) {
            // a flask takes all the bottles at once
            ItemStack flask = bottles.copyWithCount(1);
            for (ItemStack elixir = cauldron.elixir(); !elixir.isEmpty() && FlaskItem.pour(flask, elixir); elixir = cauldron.elixir()) {
                cauldron.fill();
                filled++;
            }
            if (filled > 0) player.setItemInHand(InteractionHand.MAIN_HAND, FlaskItem.exchange(player, bottles, flask));
        } else {
            ItemStack elixir = cauldron.fill();
            if (!elixir.isEmpty()) {
                filled++;
                if (!player.getAbilities().instabuild) bottles.shrink(1);
                ItemHandlerHelper.giveItemToPlayer(player, elixir);
            }
        }
        if (filled == 0) {
            tell(player, cauldron);
            return;
        }
        sound(level, pos, SoundEvents.BOTTLE_FILL, 1.0F);
        for (int i = 0; i < filled; i++) Contracts.count(player, Contract.POTIONS);
        JobEvents.pay(player, JobSources.find(JobSources.Way.CAULDRON, null), kinds * filled);
        if (kinds == Alchemy.FLOWERS) Milestones.reach(player, "elixir");
    }

    /** What it holds, or what it still needs. */
    private static void tell(Player player, CauldronEntity cauldron) {
        String missing = cauldron.missing();
        if (missing != null) {
            say(player, ChatFormatting.RED, "message.repalamod.cauldron." + missing);
            return;
        }
        Component effects = ComponentUtils.formatList(cauldron.flowers(), flower -> Alchemy.essences().get(flower.getItem()).effect().getDisplayName());
        say(player, ChatFormatting.LIGHT_PURPLE, "message.repalamod.cauldron.ready", cauldron.left(), effects);
    }

    private static void say(Player player, ChatFormatting color, String key, Object... values) {
        player.displayClientMessage(Component.translatable(key, values).withStyle(color), true);
    }

    private static void sound(Level level, BlockPos pos, SoundEvent sound, float pitch) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.8F, pitch);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof CauldronEntity cauldron) cauldron.spill().forEach(flower -> popResource(level, pos, flower));
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof CauldronEntity cauldron) || cauldron.flowers().isEmpty() || !cauldron.heated()) return;
        for (int i = 0; i < 3; i++) level.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 1.02, pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, 0.03, 0);
        level.addParticle(ParticleTypes.WITCH, pos.getX() + random.nextDouble(), pos.getY() + 1.1, pos.getZ() + random.nextDouble(), 0, 0.02, 0);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CauldronEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != MachineRegistry.CAULDRON.get()) return null;
        return (world, pos, blockState, entity) -> {
            if (world.getGameTime() % 10 == 0) Pollens.collect((ServerLevel) world, pos, (CauldronEntity) entity);
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Details.line("tooltip.repalamod.cauldron_core"));
    }
}
