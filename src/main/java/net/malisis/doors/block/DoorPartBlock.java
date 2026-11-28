package net.malisis.doors.block;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One block of a big door other than the {@link BigDoorBlock} holding it. Its state says where that block is: its shape, use,
 * redstone and breaking are the door's. It has no item and drops nothing (the door drops).
 */
public class DoorPartBlock extends Block {
    private static final int RANGE = 4;
    /** The offset to the door block along X and Z, plus 4; up and down along Y (the door block is below). */
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, 2 * RANGE);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, 5);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, 2 * RANGE);

    public DoorPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, RANGE).setValue(DY, 0).setValue(DZ, RANGE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ);
    }

    /**
     * Gets the part's state pointing at a door block.
     */
    public static BlockState pointingAt(BlockState blockState, BlockPos part, BlockPos origin) {
        return blockState.setValue(DX, part.getX() - origin.getX() + RANGE)
            .setValue(DY, part.getY() - origin.getY())
            .setValue(DZ, part.getZ() - origin.getZ() + RANGE);
    }

    /**
     * Gets the door block a part points at.
     */
    public static BlockPos getOrigin(BlockPos part, BlockState blockState) {
        return part.offset(-(blockState.getValue(DX) - RANGE), -blockState.getValue(DY), -(blockState.getValue(DZ) - RANGE));
    }

    /**
     * Gets the door block, if it is still there.
     */
    @Nullable
    private static BigDoorBlock getDoor(BlockGetter level, BlockPos origin) {
        return level.getBlockState(origin).getBlock() instanceof BigDoorBlock door ? door : null;
    }

    @Override
    protected VoxelShape getShape(BlockState blockState, BlockGetter level, BlockPos pos, CollisionContext context) {
        BlockPos origin = getOrigin(pos, blockState);
        BigDoorBlock door = getDoor(level, origin);
        if (door == null) {
            return Shapes.block();
        }
        // The cell's place in the door's frame: along the door (its facing's counter clockwise side) and up
        BlockState originState = level.getBlockState(origin);
        var along = originState.getValue(BigDoorBlock.FACING).getCounterClockWise();
        int x = (pos.getX() - origin.getX()) * along.getStepX() + (pos.getZ() - origin.getZ()) * along.getStepZ();
        return door.getCellShape(level, origin, x, pos.getY() - origin.getY());
    }

    @Override
    protected RenderShape getRenderShape(BlockState blockState) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState blockState, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        BlockPos origin = getOrigin(pos, blockState);
        BlockState originState = level.getBlockState(origin);
        return getDoor(level, origin) != null ? originState.useWithoutItem(level, player, hitResult.withPosition(origin)) : InteractionResult.PASS;
    }

    @Override
    protected void neighborChanged(BlockState blockState, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        BlockPos origin = getOrigin(pos, blockState);
        if (getDoor(level, origin) != null) {
            level.getBlockState(origin).handleNeighborChanged(level, origin, block, orientation, movedByPiston);
        }
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState blockState, boolean includeData) {
        BlockPos origin = getOrigin(pos, blockState);
        return getDoor(level, origin) != null ? level.getBlockState(origin).getCloneItemStack(level, origin, includeData) : ItemStack.EMPTY;
    }

    /**
     * Breaking a part breaks the door, which drops (unless the player is in creative).
     */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState blockState, Player player) {
        BlockPos origin = getOrigin(pos, blockState);
        if (!level.isClientSide() && getDoor(level, origin) != null) {
            if (player.isCreative()) {
                level.removeBlock(origin, false);
            } else {
                level.destroyBlock(origin, true, player);
            }
        }
        return super.playerWillDestroy(level, pos, blockState, player);
    }

    /**
     * A part removed otherwise (an explosion, a command) takes the door with it.
     */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState blockState, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        BlockPos origin = getOrigin(pos, blockState);
        if (getDoor(level, origin) != null) {
            level.destroyBlock(origin, true);
        }
        super.affectNeighborsAfterRemoval(blockState, level, pos, movedByPiston);
    }
}
