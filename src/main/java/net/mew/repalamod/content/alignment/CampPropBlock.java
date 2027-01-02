package net.mew.repalamod.content.alignment;

import net.mew.repalamod.content.bedrock.ShownEntity;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What stands in the two camps, with its model of Paladium: the nexuses, the banners, the fountain and the machines. */
public class CampPropBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public enum Form { BLOCK, LOW, BANNER }

    private final String model;
    private final Form form;

    public CampPropBlock(Properties properties, String model, Form form) {
        super(properties);
        this.model = model;
        this.form = form;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // a banner hangs on the wall that was clicked
        Direction face = context.getClickedFace();
        return defaultBlockState().setValue(FACING, form == Form.BANNER && face.getAxis().isHorizontal() ? face : context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (form) {
            case BLOCK -> Shapes.block();
            case LOW -> Block.box(1, 0, 1, 15, 13, 15);
            // the back of the banner is on the other side of where it looks
            case BANNER -> switch (state.getValue(FACING)) {
                case SOUTH -> Block.box(0, 0, 0, 16, 16, 3);
                case WEST -> Block.box(13, 0, 0, 16, 16, 16);
                case EAST -> Block.box(0, 0, 0, 3, 16, 16);
                default -> Block.box(0, 0, 13, 16, 16, 16);
            };
        };
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return form == Form.BANNER ? Shapes.empty() : getShape(state, level, pos, context);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    public static final class Entity extends ShownEntity {
        public Entity(BlockPos pos, BlockState state) {
            super(MachineRegistry.CAMP_PROP.get(), pos, state);
        }

        @Override
        public String model() {
            return getBlockState().getBlock() instanceof CampPropBlock block ? block.model : "camp/order_nexus";
        }

        @Override
        public double size() {
            return 3;
        }

        @Override
        public AABB getRenderBoundingBox() {
            return new AABB(worldPosition).inflate(3, 7, 3);
        }
    }
}
