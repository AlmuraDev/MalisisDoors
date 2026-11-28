package net.malisis.doors.block;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Set;

import net.malisis.doors.item.ForcefieldItem;
import net.malisis.doors.registry.MDItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One block of a forcefield (1.12.2: Forcefield, forcefieldDoor): a flat wall made with a {@link ForcefieldItem}, which also opens and
 * closes it and takes it down. It can't be broken otherwise.
 * <p>
 * 1.12.2 kept the whole wall in one block entity; here each block knows its axis (the wall's normal) and whether it is open, and the
 * wall is the blocks connected to it.
 */
public class ForcefieldBlock extends Block {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    /** The most blocks a wall is taken to have (the controller's energy makes 100 at most). */
    private static final int MAX_WALL = 4096;
    private static final float HALF_THICKNESS = 1 / 32F;

    public ForcefieldBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Y).setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, OPEN);
    }

    /**
     * A thin plane through the middle of the block, across the axis.
     */
    @Override
    protected VoxelShape getShape(BlockState blockState, BlockGetter level, BlockPos pos, CollisionContext context) {
        double min = 0.5 - HALF_THICKNESS, max = 0.5 + HALF_THICKNESS;
        return switch (blockState.getValue(AXIS)) {
            case X -> Shapes.box(min, 0, 0, max, 1, 1);
            case Y -> Shapes.box(0, min, 0, 1, max, 1);
            case Z -> Shapes.box(0, 0, min, 1, 1, max);
        };
    }

    /**
     * Nothing to bump into while open.
     */
    @Override
    protected VoxelShape getCollisionShape(BlockState blockState, BlockGetter level, BlockPos pos, CollisionContext context) {
        return blockState.getValue(OPEN) ? Shapes.empty() : getShape(blockState, level, pos, context);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState blockState, boolean includeData) {
        return new ItemStack(MDItems.FORCEFIELD_ITEM.get());
    }

    /**
     * With a controller: opens or closes the wall, or takes it down when sneaking (1.12.2: onBlockActivated).
     */
    @Override
    protected InteractionResult useItemOn(ItemStack itemStack, BlockState blockState, Level level, BlockPos pos, Player player, InteractionHand hand,
                                          BlockHitResult hitResult) {
        if (!(itemStack.getItem() instanceof ForcefieldItem controller)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        Set<BlockPos> wall = getWall(level, pos, blockState.getValue(AXIS));
        if (player.isShiftKeyDown()) {
            if (controller.destroyForcefield(itemStack, wall.size())) {
                for (BlockPos part : wall) {
                    level.setBlock(part, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        } else if (controller.toggleForcefield(itemStack, wall.size())) {
            boolean open = !blockState.getValue(OPEN);
            for (BlockPos part : wall) {
                level.setBlock(part, level.getBlockState(part).setValue(OPEN, open), Block.UPDATE_ALL);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Gets the wall a block is in: the forcefield blocks with the same axis connected to it across the plane.
     */
    public Set<BlockPos> getWall(BlockGetter level, BlockPos start, Direction.Axis axis) {
        Set<BlockPos> wall = new LinkedHashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        wall.add(start);
        while (!queue.isEmpty() && wall.size() < MAX_WALL) {
            BlockPos pos = queue.poll();
            for (Direction direction : Direction.values()) {
                if (direction.getAxis() == axis) {
                    continue;
                }
                BlockPos next = pos.relative(direction);
                BlockState nextState = level.getBlockState(next);
                if (!wall.contains(next) && nextState.is(this) && nextState.getValue(AXIS) == axis) {
                    wall.add(next);
                    queue.add(next);
                }
            }
        }
        return wall;
    }
}
