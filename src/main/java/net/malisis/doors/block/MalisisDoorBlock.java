package net.malisis.doors.block;

import javax.annotation.Nullable;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.movement.DoorShapes;
import net.malisis.doors.movement.IDoorMovement;
import net.malisis.doors.network.MDNetwork;
import net.malisis.doors.registry.MDBlockEntities;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A two-block door that animates (1.12.2: Door). Vanilla's door handles placement, hinges, the two halves and villagers; the bottom
 * half's {@link DoorBlockEntity} runs the movement, and the block's OPEN property follows it once the door has settled.
 * <p>
 * The block is drawn by the door renderer only; its block model just gives the breaking particles.
 */
public class MalisisDoorBlock extends DoorBlock implements EntityBlock, IDoorBlock {
    private final DoorDescriptor defaultDescriptor;
    private final String textureName;
    @Nullable
    private final String objModel;

    /**
     * @param type sounds and whether villagers and wind charges open it, like vanilla doors
     * @param defaultDescriptor how the door behaves until the door factory changes it
     * @param textureName the texture of its faces: block/[name]_upper, _lower and _side; with an OBJ model, its one texture
     * @param objModel the OBJ model it is drawn with (models/[name].obj), or null for door panels
     */
    public MalisisDoorBlock(BlockSetType type, DoorDescriptor defaultDescriptor, String textureName, @Nullable String objModel, Properties properties) {
        super(type, properties);
        this.defaultDescriptor = defaultDescriptor;
        this.textureName = textureName;
        this.objModel = objModel;
    }

    @Override
    public DoorDescriptor getDefaultDescriptor() {
        return defaultDescriptor;
    }

    @Override
    public DoorModel getDoorModel() {
        return objModel != null ? DoorModel.OBJ : DoorModel.PANELS;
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
     * Whether the door moves to the middle of the block between fences, walls, panes and bars.
     */
    protected boolean centersBetweenFences() {
        return true;
    }

    @Override
    public boolean hasSignal(Level level, BlockPos pos, BlockState blockState) {
        return level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.above());
    }

    /**
     * The other door of a double door: on the side away from the hinge, the same block, facing and movement, opposite hinge.
     */
    @Nullable
    @Override
    public DoorBlockEntity findDoubleDoor(DoorBlockEntity door) {
        Direction side = door.getFacing().getCounterClockWise();
        if (door.isHingeLeft()) {
            side = side.getOpposite();
        }
        DoorBlockEntity other = getDoor(door.getLevel(), door.getBlockPos().relative(side));
        return other != null
            && other.getBlockState().getBlock() == this
            && other.getFacing() == door.getFacing()
            && other.getMovement() == door.getMovement()
            && other.getState().isOpenOrOpening() == door.getState().isOpenOrOpening()
            && other.isHingeLeft() != door.isHingeLeft() ? other : null;
    }

    /**
     * Gets the door block entity, from either half.
     */
    @Nullable
    public static DoorBlockEntity getDoor(BlockGetter level, BlockPos pos) {
        BlockState blockState = level.getBlockState(pos);
        if (!(blockState.getBlock() instanceof MalisisDoorBlock)) {
            return null;
        }
        if (blockState.getValue(HALF) == DoubleBlockHalf.UPPER) {
            pos = pos.below();
        }
        return level.getBlockEntity(pos) instanceof DoorBlockEntity door ? door : null;
    }

    //#region Block entity

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState blockState) {
        return blockState.getValue(HALF) == DoubleBlockHalf.LOWER ? new DoorBlockEntity(pos, blockState) : null;
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
        if (level.isClientSide() || type != MDBlockEntities.DOOR.get() || blockState.getValue(HALF) != DoubleBlockHalf.LOWER) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<DoorBlockEntity>) DoorBlockEntity::serverTick;
    }

    @Override
    protected RenderShape getRenderShape(BlockState blockState) {
        return RenderShape.INVISIBLE;
    }

    //#end Block entity

    //#region Shapes

    /**
     * The shape follows the door's movement; it has none while moving (like 1.12.2).
     */
    @Override
    protected VoxelShape getShape(BlockState blockState, BlockGetter level, BlockPos pos, CollisionContext context) {
        DoorBlockEntity door = getDoor(level, pos);
        if (door == null) {
            return super.getShape(blockState, level, pos, context);
        }
        if (door.isMoving()) {
            return Shapes.empty();
        }
        IDoorMovement movement = door.getMovement();
        boolean top = blockState.getValue(HALF) == DoubleBlockHalf.UPPER;
        return DoorShapes.toShape(door.isOpened() ? movement.getOpenBox(door, top) : movement.getClosedBox(door, top),
            blockState.getValue(FACING), door.isCentered());
    }

    //#end Shapes

    //#region Opening and closing

    @Override
    protected InteractionResult useWithoutItem(BlockState blockState, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        DoorBlockEntity door = getDoor(level, pos);
        if (door == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        // Digicode doors open with their code: the player gets the digicode
        if (door.getDescriptor().hasCode() && !door.isOpened()) {
            if (player instanceof ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, new MDNetwork.OpenDigicode(door.getBlockPos()));
            }
            return InteractionResult.SUCCESS;
        }
        if (door.canUseByHand()) {
            door.openOrClose();
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Villagers, raiders and wind charges (1.12.2: toggleDoor).
     */
    @Override
    public void setOpen(@Nullable Entity sourceEntity, Level level, BlockState blockState, BlockPos pos, boolean shouldOpen) {
        DoorBlockEntity door = getDoor(level, pos);
        if (door == null || level.isClientSide() || door.getDescriptor().hasCode() || !door.canUseByHand()) {
            return;
        }
        if (shouldOpen) {
            door.open();
        } else {
            door.close();
        }
    }

    @Override
    protected void neighborChanged(BlockState blockState, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (level.isClientSide()) {
            return;
        }
        DoorBlockEntity door = getDoor(level, pos);
        if (door == null) {
            return;
        }
        boolean signal = level.hasNeighborSignal(pos)
            || level.hasNeighborSignal(pos.relative(blockState.getValue(HALF) == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN));
        if (!defaultBlockState().is(block) && signal != blockState.getValue(POWERED)) {
            // The other half copies the change (DoorBlock.updateShape)
            level.setBlock(pos, blockState.setValue(POWERED, signal), Block.UPDATE_CLIENTS);
            if (door.reactsToRedstone()) {
                door.updatePowered();
            }
        }
        if (centersBetweenFences()) {
            door.updateCentered();
        }
    }

    //#end Opening and closing
}
