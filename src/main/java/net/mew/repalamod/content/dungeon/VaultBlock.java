package net.mew.repalamod.content.dungeon;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.block.FacingBlock;
import net.mew.repalamod.content.treasure.KeyringItem;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

/** The safe at the heart of a dungeon. It opens once, and the key decides what it holds. */
public class VaultBlock extends FacingBlock {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    public VaultBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN);
    }

    /** Loot table opened by a key, or null when the item is not one. */
    @Nullable
    public static ResourceLocation rewards(ItemStack key) {
        if (key.is(ModItems.AMETHYST_KEY.get())) return RepalamodMod.id("vault/amethyst");
        if (key.is(ModItems.TITANE_KEY.get())) return RepalamodMod.id("vault/titane");
        if (key.is(ModItems.PALADIUM_KEY.get())) return RepalamodMod.id("vault/paladium");
        if (key.is(ModItems.ENDIUM_KEY.get())) return RepalamodMod.id("vault/endium");
        return null;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        ItemStack held = player.getMainHandItem();
        boolean ring = held.is(ModItems.KEYRING.get());
        ItemStack key = ring ? KeyringItem.keys(held).stream().filter(one -> rewards(one) != null).reduce((first, last) -> last).orElse(ItemStack.EMPTY) : held;
        ResourceLocation table = rewards(key);
        if (state.getValue(OPEN) || table == null) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable(state.getValue(OPEN) ? "message.repalamod.vault.empty" : "message.repalamod.vault.locked"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level instanceof ServerLevel server) {
            level.setBlockAndUpdate(pos, state.setValue(OPEN, true));
            if (!player.getAbilities().instabuild) {
                if (ring) KeyringItem.take(held, one -> rewards(one) != null);
                else key.shrink(1);
            }
            LootParams params = new LootParams.Builder(server).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                    .withLuck(player.getLuck()).create(LootContextParamSets.CHEST);
            server.getServer().getLootData().getLootTable(table).getRandomItems(params, stack -> popResourceFromFace(level, pos, state.getValue(FACING), stack));
            level.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0F, 0.6F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
