package net.mew.repalamod.content.lucky;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.Details;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A slot machine: it opens a screen whose reels draw an event. It can be broken and taken back, but one that is broken
 * while it turns is lost, and its event with it.
 */
public class LuckyBlock extends Block {
    public static final BooleanProperty OPENED = BooleanProperty.create("opened");
    private final String tier;
    private final LuckyPool pool;
    private final boolean onlyGood;

    public LuckyBlock(Properties properties, String tier, LuckyPool pool, boolean onlyGood) {
        super(properties);
        this.tier = tier;
        this.pool = pool;
        this.onlyGood = onlyGood;
        registerDefaultState(defaultBlockState().setValue(OPENED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPENED);
    }

    public ResourceLocation rewards() {
        return RepalamodMod.id("lucky/" + tier);
    }

    public LuckyPool pool() {
        return pool;
    }

    public boolean onlyGood() {
        return onlyGood;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> lines, TooltipFlag flag) {
        long count = pool.happening(Profiles.current()).stream().filter(event -> !onlyGood || event.tone() == LuckyEvent.Tone.GOOD).count();
        lines.add(Details.line(onlyGood ? "tooltip.repalamod.lucky_block.good" : "tooltip.repalamod.lucky_block", count));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!Profiles.of(level).is(Toggle.LUCKY_BLOCKS)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) LuckyOpenings.show(server, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return state.getValue(OPENED) ? List.of() : super.getDrops(state, params);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!now.is(this) && level instanceof ServerLevel server) LuckyOpenings.cancel(server, pos);
        super.onRemove(state, level, pos, now, moved);
    }
}
