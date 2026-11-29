package net.malisis.doors.block;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;


import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.movement.DoorShapes;
import net.malisis.doors.registry.MDBlockEntities;
import net.malisis.doors.registry.MDBlocks;
import net.malisis.doors.registry.MDDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A door bigger than a block (1.12.2: BigDoor and Door3x3): this block holds the {@link DoorBlockEntity}, the rest of the door is
 * {@link DoorPartBlock}s pointing back at it (1.12.2 reached past the block with MalisisCore's chunk collision instead).
 * <p>
 * In the door's own frame (facing south) the door stands at the south edge of its row of blocks, which runs along +X.
 */
public class BigDoorBlock extends HorizontalDirectionalBlock implements EntityBlock, IDoorBlock, IMultiDoorBlock {
    /** The woods, in the order to match block ids against (dark oak before oak). */
    public static final List<String> WOODS = List.of("dark_oak", "oak", "spruce", "birch", "jungle", "acacia");

    /**
     * The door's size and shapes, in its own frame.
     */
    public enum Size {
        /** Carriage and medieval doors: 4 wide, 5 high, starting at this block. */
        CARRIAGE(0, 3, 5,
            List.of(new AABB(0, 0, 1 - DOOR_WIDTH, 4, 5, 1)),
            List.of(new AABB(0, 0, -0.5, 0.5, 4, 1), new AABB(3.5, 0, -0.5, 4, 4, 1), new AABB(0, 4, 1 - DOOR_WIDTH, 4, 5, 1)), false),
        /** 3x3 doors: 3 wide and high, around this block. */
        DOOR_3X3(-1, 1, 3,
            List.of(new AABB(-1, 0, 1 - DOOR_WIDTH, 2, 3, 1)),
            List.of(new AABB(-1, 0, -0.5, DOOR_WIDTH - 1, 3, 1), new AABB(2 - DOOR_WIDTH, 0, -0.5, 2, 3, 1)), false),
        /**
         * The hi-tech door: 3 wide and 2 high around this block, in the middle of the blocks. Open, it keeps its outline, to be clicked
         * shut, and can be walked through (1.12.2: ModelDoor).
         */
        HITECH(-1, 1, 2,
            List.of(new AABB(-1, 0, 0.375, 2, 2, 0.625)),
            List.of(new AABB(-1, 0, 0.375, 2, 2, 0.625)), true);

        final int minX, maxX, height;
        final List<AABB> closed, open;
        /** Whether the door lets entities through while open or moving. */
        final boolean walkThroughOpen;

        Size(int minX, int maxX, int height, List<AABB> closed, List<AABB> open, boolean walkThroughOpen) {
            this.minX = minX;
            this.maxX = maxX;
            this.height = height;
            this.closed = closed;
            this.open = open;
            this.walkThroughOpen = walkThroughOpen;
        }
    }

    private final Size size;
    private final DoorDescriptor defaultDescriptor;
    private final DoorModel model;
    private final String textureName;
    @Nullable
    private final String objModel;
    /** The wood of a wooden 3x3 door, null for metal and carriage doors. */
    @Nullable
    private final String ownWood;
    /** Whether the door is drawn from the vanilla door of its wood (the large double doors). */
    private final boolean vanilla;

    public BigDoorBlock(Size size, DoorDescriptor defaultDescriptor, DoorModel model, String textureName, @Nullable String objModel,
                        @Nullable String ownWood, boolean vanilla, Properties properties) {
        super(properties);
        this.size = size;
        this.defaultDescriptor = defaultDescriptor;
        this.model = model;
        this.textureName = textureName;
        this.objModel = objModel;
        this.ownWood = ownWood;
        this.vanilla = vanilla;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    //#region Door block

    @Override
    public DoorDescriptor getDefaultDescriptor() {
        return defaultDescriptor;
    }

    @Override
    public DoorModel getDoorModel() {
        return model;
    }

    @Override
    public String getTextureName() {
        return textureName;
    }

    @Nullable
    @Override
    public String getObjModel() {
        return objModel;
    }

    /**
     * Whether the door can be shown in another wood (wooden 3x3 doors and large double doors).
     */
    public boolean isWooden() {
        return ownWood != null;
    }

    /**
     * Gets the texture of a 3x3 door shown in a wood, under block/.
     *
     * @param wood the wood, null for the door's own
     */
    public String getWoodTexture(@Nullable String wood) {
        if (ownWood == null) {
            return textureName;
        }
        String shown = wood != null && WOODS.contains(wood) ? wood : ownWood;
        if (vanilla) {
            // The vanilla oak door's textures are door_wood_*
            return "big_door_3x3/door_" + (shown.equals("oak") ? "wood" : shown);
        }
        return shown.equals(ownWood) ? textureName : "big_door_3x3/" + ownWood + "_" + shown;
    }

    @Override
    public boolean hasSignal(Level level, BlockPos pos, BlockState blockState) {
        for (BlockPos cell : cells(pos, blockState.getValue(FACING))) {
            if (level.hasNeighborSignal(cell)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    @Override
    public DoorBlockEntity findDoubleDoor(DoorBlockEntity door) {
        return null;
    }

    /**
     * The whole door's area, widened by 1.5 blocks in front and behind (1.12.2: BigDoorSettings.hasPlayerNear).
     */
    @Override
    public AABB getDetectionArea(DoorBlockEntity door) {
        Direction facing = door.getFacing();
        AABB area = new AABB(door.getBlockPos());
        for (BlockPos cell : cells(door.getBlockPos(), facing)) {
            area = area.minmax(new AABB(cell));
        }
        return facing.getAxis() == Direction.Axis.Z ? area.inflate(0, 0, 1.5) : area.inflate(1.5, 0, 0);
    }

    //#end Door block

    //#region Cells

    /**
     * Gets the world position of a cell of the door.
     *
     * @param x the cell's place along the door
     * @param y its height
     */
    public static BlockPos cellPos(BlockPos origin, Direction facing, int x, int y) {
        // The frame's +X is the facing's counter clockwise side
        return origin.relative(facing.getCounterClockWise(), x).above(y);
    }

    /**
     * Gets every block of the door, this one first.
     */
    public List<BlockPos> cells(BlockPos origin, Direction facing) {
        List<BlockPos> cells = new ArrayList<>();
        cells.add(origin);
        for (int y = 0; y < size.height; y++) {
            for (int x = size.minX; x <= size.maxX; x++) {
                if (x != 0 || y != 0) {
                    cells.add(cellPos(origin, facing, x, y));
                }
            }
        }
        return cells;
    }

    @Override
    public List<BlockPos> getPartPositions(BlockPos origin, BlockState originState) {
        List<BlockPos> cells = cells(origin, originState.getValue(FACING));
        return cells.subList(1, cells.size());
    }

    @Override
    public VoxelShape getPartShape(BlockGetter level, BlockPos origin, BlockState originState, BlockPos part) {
        // The cell's place in the door's frame: along the door (its facing's counter clockwise side) and up
        Direction along = originState.getValue(FACING).getCounterClockWise();
        int x = (part.getX() - origin.getX()) * along.getStepX() + (part.getZ() - origin.getZ()) * along.getStepZ();
        return getCellShape(level, origin, x, part.getY() - origin.getY());
    }

    @Override
    public VoxelShape getPartCollisionShape(BlockGetter level, BlockPos origin, BlockState originState, BlockPos part) {
        return isWalkedThrough(level, origin) ? Shapes.empty() : getPartShape(level, origin, originState, part);
    }

    /**
     * Whether the door lets entities through now: a door that can be walked through open, while open or moving.
     */
    private boolean isWalkedThrough(BlockGetter level, BlockPos origin) {
        return size.walkThroughOpen && level.getBlockEntity(origin) instanceof DoorBlockEntity door && (door.isMoving() || door.isOpened());
    }

    /**
     * Gets the shape of one cell of the door: the door's shapes, open (or moving) or closed, cut to the cell.
     */
    public VoxelShape getCellShape(BlockGetter level, BlockPos origin, int x, int y) {
        if (!(level.getBlockEntity(origin) instanceof DoorBlockEntity door)) {
            return Shapes.block();
        }
        Direction facing = door.getFacing();
        VoxelShape shape = Shapes.empty();
        for (AABB box : door.isMoving() || door.isOpened() ? size.open : size.closed) {
            shape = Shapes.or(shape, DoorShapes.toShape(box.move(-x, -y, 0), facing, false));
        }
        return shape;
    }

    //#end Cells

    //#region Placing and breaking

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        Level level = context.getLevel();
        for (BlockPos cell : cells(context.getClickedPos(), facing)) {
            if (!level.isInsideBuildHeight(cell.getY()) || !level.getBlockState(cell).canBeReplaced(context)) {
                return null;
            }
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState blockState, @Nullable LivingEntity by, ItemStack itemStack) {
        super.setPlacedBy(level, pos, blockState, by, itemStack);
        if (level.isClientSide()) {
            return;
        }
        Direction facing = blockState.getValue(FACING);
        for (BlockPos cell : cells(pos, facing)) {
            if (!cell.equals(pos)) {
                level.setBlock(cell, DoorPartBlock.pointingAt(MDBlocks.DOOR_PART.get().defaultBlockState(), cell, pos), Block.UPDATE_ALL);
            }
        }
        // A wooden 3x3 door without a wood takes the one around it
        if (isWooden() && !itemStack.has(MDDataComponents.DOOR_WOOD.get()) && level.getBlockEntity(pos) instanceof DoorBlockEntity door) {
            door.setWood(findWoodAround(level, pos, facing));
        }
    }

    /**
     * The most common wood in the columns beside the door and the row above it, so the door matches the planks it is set in.
     */
    @Nullable
    private String findWoodAround(Level level, BlockPos origin, Direction facing) {
        List<BlockPos> around = new ArrayList<>();
        for (int y = 0; y < size.height; y++) {
            around.add(cellPos(origin, facing, size.minX - 1, y));
            around.add(cellPos(origin, facing, size.maxX + 1, y));
        }
        for (int x = size.minX; x <= size.maxX; x++) {
            around.add(cellPos(origin, facing, x, size.height));
        }
        int[] counts = new int[WOODS.size()];
        for (BlockPos pos : around) {
            String path = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getPath();
            for (int i = 0; i < WOODS.size(); i++) {
                if (path.startsWith(WOODS.get(i) + "_")) {
                    counts[i]++;
                    break;
                }
            }
        }
        int best = -1;
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] > 0 && (best < 0 || counts[i] > counts[best])) {
                best = i;
            }
        }
        return best < 0 ? null : WOODS.get(best);
    }

    /**
     * Removes the rest of the door with this block.
     */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState blockState, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        for (BlockPos cell : cells(pos, blockState.getValue(FACING))) {
            BlockState cellState = level.getBlockState(cell);
            if (cellState.getBlock() instanceof DoorPartBlock && DoorPartBlock.getOrigin(cell, cellState).equals(pos)) {
                level.setBlock(cell, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        super.affectNeighborsAfterRemoval(blockState, level, pos, movedByPiston);
    }

    //#end Placing and breaking

    //#region Block entity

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

    //#end Block entity

    //#region Shapes and use

    @Override
    protected VoxelShape getShape(BlockState blockState, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getCellShape(level, pos, 0, 0);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState blockState, BlockGetter level, BlockPos pos, CollisionContext context) {
        return isWalkedThrough(level, pos) ? Shapes.empty() : getCellShape(level, pos, 0, 0);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState blockState, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof DoorBlockEntity door && door.canUseByHand()) {
            door.openOrClose();
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState blockState, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof DoorBlockEntity door && door.reactsToRedstone()) {
            door.updatePowered();
        }
    }

    //#end Shapes and use
}
