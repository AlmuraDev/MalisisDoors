package net.malisis.doors.block;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One block of a big door or rusty hatch other than the block holding it ({@link IMultiDoorBlock}). Its state says where that block is: its shape, use,
 * redstone and breaking are the door's. It has no item and drops nothing (the door drops).
 */
public class DoorPartBlock extends Block {
    private static final int RANGE = 4;
    /** The offset to the door block along X and Z, plus 4; along Y, the door block is below (or above when {@link #DOWN}). */
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, 2 * RANGE);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, 5);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, 2 * RANGE);
    /** Whether the part is below the door block (a rusty hatch's shaft going down). */
    public static final BooleanProperty DOWN = BooleanProperty.create("down");

    public DoorPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, RANGE).setValue(DY, 0).setValue(DZ, RANGE).setValue(DOWN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, DOWN);
    }

    /**
     * Gets the part's state pointing at a door block.
     */
    public static BlockState pointingAt(BlockState blockState, BlockPos part, BlockPos origin) {
        int dy = part.getY() - origin.getY();
        return blockState.setValue(DX, part.getX() - origin.getX() + RANGE)
            .setValue(DY, Math.abs(dy))
            .setValue(DZ, part.getZ() - origin.getZ() + RANGE)
            .setValue(DOWN, dy < 0);
    }

    /**
     * Gets the door block a part points at.
     */
    public static BlockPos getOrigin(BlockPos part, BlockState blockState) {
        int dy = blockState.getValue(DOWN) ? -blockState.getValue(DY) : blockState.getValue(DY);
        return part.offset(-(blockState.getValue(DX) - RANGE), -dy, -(blockState.getValue(DZ) - RANGE));
    }

    /**
     * Gets the door block, if it is still there.
     */
    @Nullable
    private static IMultiDoorBlock getDoor(BlockGetter level, BlockPos origin) {
        return level.getBlockState(origin).getBlock() instanceof IMultiDoorBlock door ? door : null;
    }

    @Override
    protected VoxelShape getShape(BlockState blockState, BlockGetter level, BlockPos pos, CollisionContext context) {
        BlockPos origin = getOrigin(pos, blockState);
        IMultiDoorBlock door = getDoor(level, origin);
        return door != null ? door.getPartShape(level, origin, level.getBlockState(origin), pos) : Shapes.block();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState blockState, BlockGetter level, BlockPos pos, CollisionContext context) {
        BlockPos origin = getOrigin(pos, blockState);
        IMultiDoorBlock door = getDoor(level, origin);
        return door != null ? door.getPartCollisionShape(level, origin, level.getBlockState(origin), pos) : Shapes.block();
    }

    @Override
    public boolean isLadder(BlockState blockState, LevelReader level, BlockPos pos, LivingEntity entity) {
        BlockPos origin = getOrigin(pos, blockState);
        IMultiDoorBlock door = getDoor(level, origin);
        return door != null && door.isPartLadder(level, origin, level.getBlockState(origin), pos);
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
