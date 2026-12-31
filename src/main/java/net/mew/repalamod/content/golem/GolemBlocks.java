package net.mew.repalamod.content.golem;

import net.mew.repalamod.content.block.Multiblock;
import net.mew.repalamod.content.faction.FactionEvents;
import net.mew.repalamod.content.machine.MachineBlock;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/** The heart of the golem, the keeper of its soul and the box where it works. */
public final class GolemBlocks {
    private GolemBlocks() {}

    /** Between two blocks of paladium and above a third one, a guardian stone gives it life. */
    public static class Heart extends Block {
        public Heart(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            ItemStack stone = player.getItemInHand(hand);
            if (!stone.is(ModItems.GUARDIAN_STONE.get())) return InteractionResult.PASS;
            if (!(level instanceof ServerLevel world) || !(player instanceof ServerPlayer owner)) return InteractionResult.SUCCESS;
            if (!Profiles.server().is(Toggle.GOLEMS)) return Golems.say(owner, "message.repalamod.disabled");
            for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
                List<BlockPos> body = List.of(pos.relative(axis, 1), pos.relative(axis, -1), pos.below());
                if (!body.stream().allMatch(part -> level.getBlockState(part).is(ModBlocks.PALADIUM_SET.block().get()))) continue;
                if (!FactionEvents.mayBuild(player, level, pos)) return InteractionResult.FAIL;
                GolemSheet sheet = GolemItems.read(stone);
                if (sheet == null) sheet = new GolemSheet();
                if (!Golems.hasRoom(world, pos, sheet)) return Golems.say(owner, "golem.repalamod.crowded");
                body.forEach(part -> level.destroyBlock(part, false));
                level.destroyBlock(pos, false);
                Golems.raise(world, pos.below(), sheet, owner, false);
                if (!player.getAbilities().instabuild) stone.shrink(1);
                return InteractionResult.CONSUME;
            }
            return Golems.say(owner, "golem.repalamod.shape");
        }
    }

    public static class Keeper extends Block {
        public Keeper(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (level.isClientSide) return InteractionResult.SUCCESS;
            player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new KeeperMenu(id, inventory, GolemKeeper.of(level.getServer()).stones(player.getUUID()), ContainerLevelAccess.create(level, pos)), getName()));
            return InteractionResult.CONSUME;
        }
    }

    /** Twenty-five frames around a source of angelic water, and this block in the middle of a side. */
    public static class Box extends MachineBlock {
        public static final Multiblock SHAPE = new Multiblock("guardian_box", ModBlocks.GUARDIAN_BOX_BLOCK, ModBlocks.GUARDIAN_BOX_FRAME, ModBlocks.GUARDIAN_BOX_FRAME, ModBlocks.ANGELIC_WATER, ModItems.ANGELIC_WATER_BUCKET);

        public Box(Properties properties) {
            super(properties, GuardianBoxEntity::new);
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (SHAPE.isValid(level, pos)) return super.use(state, level, pos, player, hand, hit);
            if (level.isClientSide) Multiblock.onIncomplete.show(SHAPE, pos, state.getValue(FACING));
            else player.displayClientMessage(Component.translatable("golem.repalamod.box.shape"), true);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
