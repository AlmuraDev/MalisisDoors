package net.malisis.doors.block;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.movement.DoorShapes;
import net.malisis.doors.registry.MDBlockEntities;
import net.malisis.doors.registry.MDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A 2x2 hatch closing a shaft (1.12.2: RustyHatch, rustyHatch): placed against a wall, on the floor of the block (its shaft goes 2
 * blocks down) or, clicked on the upper half, on its ceiling (the shaft goes 2 blocks up). Its wheel spins, then it swings up
 * against the wall; the shaft's far wall gets rungs where there is a solid block behind them.
 * <p>
 * In the door's own frame (facing south, the wall on the north side): the hatch covers X -1 to 1 and Z 0 to 2; this block is at
 * X 0, Z 0, the rest of the hatch and shaft are {@link DoorPartBlock}s.
 */
public class RustyHatchBlock extends HorizontalDirectionalBlock implements EntityBlock, IDoorBlock, IMultiDoorBlock {
    public static final BooleanProperty TOP = BooleanProperty.create("top");
    private static final float F = 0.125F;
    /** A rung's depth from the shaft wall (1.12.2: RustyLadder's bounding box). */
    private static final float RUNG = 0.1875F;

    private final DoorDescriptor defaultDescriptor;

    public RustyHatchBlock(DoorDescriptor defaultDescriptor, Properties properties) {
        super(properties);
        this.defaultDescriptor = defaultDescriptor;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TOP, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TOP);
    }

    //#region Door block

    @Override
    public DoorDescriptor getDefaultDescriptor() {
        return defaultDescriptor;
    }

    @Override
    public DoorModel getDoorModel() {
        return DoorModel.RUSTY_HATCH;
    }

    @Override
    public String getTextureName() {
        return "rusty_hatch";
    }

    @Nullable
    @Override
    public String getObjModel() {
        return "rusty_hatch";
    }

    /**
     * 1.12.2's rusty hatch ignored redstone.
     */
    @Override
    public boolean hasSignal(Level level, BlockPos pos, BlockState blockState) {
        return false;
    }

    @Nullable
    @Override
    public DoorBlockEntity findDoubleDoor(DoorBlockEntity door) {
        return null;
    }

    //#end Door block

    //#region Cells

    /**
     * A block of the hatch and shaft, in the door's own frame.
     */
    public record Cell(int x, int y, int z) {}

    public static List<Cell> cells(BlockState blockState) {
        int bottom = blockState.getValue(TOP) ? 0 : -2;
        List<Cell> cells = new ArrayList<>();
        for (int y = bottom; y <= bottom + 2; y++) {
            for (int x = -1; x <= 0; x++) {
                for (int z = 0; z <= 1; z++) {
                    cells.add(new Cell(x, y, z));
                }
            }
        }
        return cells;
    }

    @Override
    public List<BlockPos> getPartPositions(BlockPos origin, BlockState originState) {
        List<BlockPos> parts = new ArrayList<>();
        for (Cell cell : cells(originState)) {
            BlockPos pos = cellPos(origin, originState.getValue(FACING), cell);
            if (!pos.equals(origin)) {
                parts.add(pos);
            }
        }
        return parts;
    }

    public static BlockPos cellPos(BlockPos origin, Direction facing, Cell cell) {
        // The frame's +X is the facing's counter clockwise side, +Z the facing
        return origin.relative(facing.getCounterClockWise(), cell.x()).relative(facing, cell.z()).above(cell.y());
    }

    private static Cell cellOf(BlockPos origin, Direction facing, BlockPos pos) {
        Direction along = facing.getCounterClockWise();
        int dx = pos.getX() - origin.getX(), dz = pos.getZ() - origin.getZ();
        return new Cell(dx * along.getStepX() + dz * along.getStepZ(), pos.getY() - origin.getY(), dx * facing.getStepX() + dz * facing.getStepZ());
    }

    /**
     * Whether a block of the shaft has rungs: on the far row, with a solid block behind (1.12.2: shouldLadder).
     */
    public static boolean hasRungs(BlockGetter level, BlockPos origin, BlockState originState, Cell cell) {
        if (cell.z() != 1) {
            return false;
        }
        Direction facing = originState.getValue(FACING);
        BlockPos behind = cellPos(origin, facing, cell).relative(facing);
        return level.getBlockState(behind).isFaceSturdy(level, behind, facing.getOpposite());
    }

    @Override
    public VoxelShape getPartShape(BlockGetter level, BlockPos origin, BlockState originState, BlockPos part) {
        Direction facing = originState.getValue(FACING);
        Cell cell = cellOf(origin, facing, part);
        boolean top = originState.getValue(TOP);
        List<AABB> boxes = new ArrayList<>();
        if (level.getBlockEntity(origin) instanceof DoorBlockEntity door && !door.isMoving()) {
            if (door.isOpened()) {
                boxes.add(new AABB(-1 + F, top ? 1 : -2 + 2 * F, F, 1 - F, top ? 3 - 2 * F : 0, 2 * F));
            } else {
                boxes.add(new AABB(-1, top ? 1 - F : 0, 0, 1, top ? 1 : F, 2));
            }
        }
        if (hasRungs(level, origin, originState, cell)) {
            boxes.add(new AABB(cell.x(), cell.y(), 2 - RUNG, cell.x() + 1, cell.y() + 1, 2));
        }
        VoxelShape shape = Shapes.empty();
        for (AABB box : boxes) {
            shape = Shapes.or(shape, DoorShapes.toShape(box.move(-cell.x(), -cell.y(), -cell.z()), facing, false));
        }
        return shape;
    }

    @Override
    public boolean isPartLadder(BlockGetter level, BlockPos origin, BlockState originState, BlockPos part) {
        return hasRungs(level, origin, originState, cellOf(origin, originState.getValue(FACING), part));
    }

    //#end Cells

    //#region Placing and breaking

    /**
     * Placed against the side of a solid block, facing away from it.
     */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        if (side.getAxis().isVertical()) {
            return null;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockPos wall = pos.relative(side.getOpposite());
        if (!level.getBlockState(wall).isFaceSturdy(level, wall, side)) {
            return null;
        }
        BlockState blockState = defaultBlockState().setValue(FACING, side).setValue(TOP, context.getClickLocation().y - pos.getY() > 0.5);
        for (Cell cell : cells(blockState)) {
            BlockPos cellPos = cellPos(pos, side, cell);
            if (!level.isInsideBuildHeight(cellPos.getY()) || !level.getBlockState(cellPos).canBeReplaced(context)) {
                return null;
            }
        }
        return blockState;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState blockState, @Nullable LivingEntity by, ItemStack itemStack) {
        super.setPlacedBy(level, pos, blockState, by, itemStack);
        if (level.isClientSide()) {
            return;
        }
        for (Cell cell : cells(blockState)) {
            BlockPos cellPos = cellPos(pos, blockState.getValue(FACING), cell);
            if (!cellPos.equals(pos)) {
                level.setBlock(cellPos, DoorPartBlock.pointingAt(MDBlocks.DOOR_PART.get().defaultBlockState(), cellPos, pos), Block.UPDATE_ALL);
            }
        }
    }

    /**
     * Removes the rest of the hatch with this block.
     */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState blockState, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        for (Cell cell : cells(blockState)) {
            BlockPos cellPos = cellPos(pos, blockState.getValue(FACING), cell);
            BlockState cellState = level.getBlockState(cellPos);
            if (cellState.getBlock() instanceof DoorPartBlock && DoorPartBlock.getOrigin(cellPos, cellState).equals(pos)) {
                level.setBlock(cellPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        super.affectNeighborsAfterRemoval(blockState, level, pos, movedByPiston);
    }

    //#end Placing and breaking

    //#region Block entity, shapes and use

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

    @Override
    protected VoxelShape getShape(BlockState blockState, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getPartShape(level, pos, blockState, pos);
    }

    /**
     * Opens or closes the hatch, once it has finished moving.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState blockState, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof DoorBlockEntity door && !door.isMoving()) {
            door.openOrClose();
        }
        return InteractionResult.SUCCESS;
    }

    //#end Block entity, shapes and use
}
