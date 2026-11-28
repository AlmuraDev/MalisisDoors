package net.malisis.doors.block;

import javax.annotation.Nullable;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.movement.DoorShapes;
import net.malisis.doors.movement.IDoorMovement;
import net.malisis.doors.registry.MDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A trapdoor that animates (1.12.2: TrapDoor): vanilla's trapdoor handles placement (facing, upper or lower half, water), its
 * {@link DoorBlockEntity} runs the movement. Drawn by the door renderer as a thin slab.
 */
public class SlidingTrapDoorBlock extends TrapDoorBlock implements EntityBlock, IDoorBlock {
    private final DoorDescriptor defaultDescriptor;
    private final String textureName;

    public SlidingTrapDoorBlock(BlockSetType type, DoorDescriptor defaultDescriptor, String textureName, Properties properties) {
        super(type, properties);
        this.defaultDescriptor = defaultDescriptor;
        this.textureName = textureName;
    }

    @Override
    public DoorDescriptor getDefaultDescriptor() {
        return defaultDescriptor;
    }

    @Override
    public DoorModel getDoorModel() {
        return DoorModel.TRAPDOOR;
    }

    @Override
    public String getTextureName() {
        return textureName;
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

    @Nullable
    private static DoorBlockEntity getDoor(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof DoorBlockEntity door ? door : null;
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
        return DoorShapes.toShape(door.isOpened() ? movement.getOpenBox(door, false) : movement.getClosedBox(door, false),
            blockState.getValue(FACING), false);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState blockState, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        DoorBlockEntity door = getDoor(level, pos);
        if (door == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide() && door.canUseByHand()) {
            door.openOrClose();
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState blockState, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (level.isClientSide()) {
            return;
        }
        DoorBlockEntity door = getDoor(level, pos);
        boolean signal = level.hasNeighborSignal(pos);
        if (door != null && signal != blockState.getValue(POWERED)) {
            level.setBlock(pos, blockState.setValue(POWERED, signal), Block.UPDATE_CLIENTS);
            if (door.reactsToRedstone()) {
                door.updatePowered();
            }
        }
    }
}
