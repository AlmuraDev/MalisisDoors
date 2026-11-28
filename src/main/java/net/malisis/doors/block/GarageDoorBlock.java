package net.malisis.doors.block;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.DoorState;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.movement.DoorShapes;
import net.malisis.doors.registry.MDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One panel of a garage door (1.12.2: GarageDoor): panels stacked in columns, opened by redstone only. A column's panels rise one
 * after the other and roll back along the ceiling; the columns beside it open with it.
 */
public class GarageDoorBlock extends HorizontalDirectionalBlock implements EntityBlock, IDoorBlock {
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** The ticks each panel of a column takes (1.12.2: maxOpenTime). */
    public static final int TICKS_PER_PANEL = 10;
    private static final AABB PANEL = new AABB(0, 0, 0.5 - DOOR_WIDTH / 2, 1, 1, 0.5 + DOOR_WIDTH / 2);

    private final DoorDescriptor defaultDescriptor;

    public GarageDoorBlock(DoorDescriptor defaultDescriptor, Properties properties) {
        super(properties);
        this.defaultDescriptor = defaultDescriptor;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    //#region Door block

    @Override
    public DoorDescriptor getDefaultDescriptor() {
        return defaultDescriptor;
    }

    @Override
    public DoorModel getDoorModel() {
        return DoorModel.GARAGE;
    }

    @Override
    public String getTextureName() {
        return "garage_door";
    }

    @Override
    public boolean hasSignal(Level level, BlockPos pos, BlockState blockState) {
        return level.hasNeighborSignal(pos);
    }

    @Nullable
    @Override
    public DoorBlockEntity findDoubleDoor(DoorBlockEntity door) {
        return null;
    }

    //#end Door block

    //#region Columns

    private static boolean isPanel(BlockGetter level, BlockPos pos, Direction facing) {
        BlockState blockState = level.getBlockState(pos);
        return blockState.getBlock() instanceof GarageDoorBlock && blockState.getValue(FACING) == facing;
    }

    /**
     * Gets the top panel of the column a panel is in.
     */
    public static BlockPos getTop(BlockGetter level, BlockPos pos, Direction facing) {
        while (isPanel(level, pos.above(), facing)) {
            pos = pos.above();
        }
        return pos;
    }

    /**
     * Gets the panels of a column, from the top one down.
     */
    public static List<BlockPos> getColumn(BlockGetter level, BlockPos top, Direction facing) {
        List<BlockPos> column = new ArrayList<>();
        for (BlockPos pos = top; isPanel(level, pos, facing); pos = pos.below()) {
            column.add(pos);
        }
        return column;
    }

    /**
     * Opens or closes a panel's column, and the columns beside it (1.12.2: GarageDoorTileEntity.setPowered).
     */
    private static void setPowered(Level level, BlockPos pos, Direction facing, boolean powered, Set<BlockPos> done) {
        BlockPos top = getTop(level, pos, facing);
        if (!done.add(top) || !(level.getBlockEntity(top) instanceof DoorBlockEntity topDoor)) {
            return;
        }
        DoorState state = topDoor.getState();
        if (powered ? state.isOpenOrOpening() : !state.isOpenOrOpening()) {
            return;
        }
        List<BlockPos> column = getColumn(level, top, facing);
        for (BlockPos panel : column) {
            if (level.getBlockEntity(panel) instanceof DoorBlockEntity door) {
                door.getDescriptor().setOpeningTime(column.size() * TICKS_PER_PANEL);
                door.setDoorState(powered ? DoorState.OPENING : DoorState.CLOSING);
                level.setBlock(panel, level.getBlockState(panel).setValue(POWERED, powered), Block.UPDATE_CLIENTS);
            }
        }
        for (Direction side : new Direction[] { facing.getClockWise(), facing.getCounterClockWise() }) {
            if (isPanel(level, top.relative(side), facing)) {
                setPowered(level, top.relative(side), facing, powered, done);
            }
        }
    }

    //#end Columns

    /**
     * Placed facing the player, or like the panel above or below it.
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (BlockPos neighbor : new BlockPos[] { context.getClickedPos().above(), context.getClickedPos().below() }) {
            BlockState neighborState = context.getLevel().getBlockState(neighbor);
            if (neighborState.getBlock() instanceof GarageDoorBlock) {
                return defaultBlockState().setValue(FACING, neighborState.getValue(FACING));
            }
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void neighborChanged(BlockState blockState, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (level.isClientSide() || block instanceof GarageDoorBlock || !(level.getBlockEntity(pos) instanceof DoorBlockEntity door) || door.isMoving()) {
            return;
        }
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != blockState.getValue(POWERED)) {
            setPowered(level, pos, blockState.getValue(FACING), powered, new HashSet<>());
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState blockState) {
        return new DoorBlockEntity(pos, blockState);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
        return level.isClientSide() || type != MDBlockEntities.DOOR.get() ? null
            : (BlockEntityTicker<T>) (BlockEntityTicker<DoorBlockEntity>) DoorBlockEntity::serverTick;
    }

    @Override
    protected RenderShape getRenderShape(BlockState blockState) {
        return RenderShape.INVISIBLE;
    }

    /**
     * A panel in the middle of the block while closed; nothing while moving or open.
     */
    @Override
    protected VoxelShape getShape(BlockState blockState, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (level.getBlockEntity(pos) instanceof DoorBlockEntity door && door.getState() != DoorState.CLOSED) {
            return Shapes.empty();
        }
        return DoorShapes.toShape(PANEL, blockState.getValue(FACING), false);
    }
}
