package net.malisis.doors.block;

import javax.annotation.Nullable;

import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * How an animated fence gate behaves, for the camo fence gate ({@link CamoFenceGateBlock}) and vanilla's (through a mixin). Each
 * method returns null, or false, when the gate has no block entity, so the block falls back to vanilla's behavior.
 */
public final class GateLogic {
    private GateLogic() {}

    @Nullable
    public static DoorBlockEntity getDoor(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof DoorBlockEntity door ? door : null;
    }

    /**
     * The gate next to this one along its length, with the same block and axis.
     */
    @Nullable
    public static DoorBlockEntity findDoubleDoor(Block self, DoorBlockEntity door) {
        Direction side = door.getFacing().getClockWise();
        for (Direction direction : new Direction[] { side, side.getOpposite() }) {
            DoorBlockEntity other = getDoor(door.getLevel(), door.getBlockPos().relative(direction));
            if (other != null && other.getBlockState().getBlock() == self && other.getFacing().getAxis() == door.getFacing().getAxis()) {
                return other;
            }
        }
        return null;
    }

    /**
     * No collision while moving or open (vanilla's open gate has none either), else null for the usual one.
     */
    @Nullable
    public static VoxelShape getCollisionShape(BlockGetter level, BlockPos pos) {
        DoorBlockEntity door = getDoor(level, pos);
        return door != null && (door.isMoving() || door.isOpened()) ? Shapes.empty() : null;
    }

    /**
     * Opening from behind turns the gate (and its double) to open away from the player, like vanilla.
     */
    @Nullable
    public static InteractionResult use(BlockState blockState, Level level, BlockPos pos, Player player) {
        DoorBlockEntity door = getDoor(level, pos);
        if (door == null) {
            return null;
        }
        if (level.isClientSide() || !door.canUseByHand()) {
            return InteractionResult.SUCCESS;
        }
        if (!door.getState().isOpenOrOpening()) {
            Direction looking = player.getDirection();
            if (blockState.getValue(FenceGateBlock.FACING) == looking.getOpposite()) {
                DoorBlockEntity other = door.getDoubleDoor();
                level.setBlock(pos, blockState.setValue(FenceGateBlock.FACING, looking), Block.UPDATE_CLIENTS);
                if (other != null) {
                    level.setBlock(other.getBlockPos(), other.getBlockState().setValue(FenceGateBlock.FACING, looking), Block.UPDATE_CLIENTS);
                }
            }
        }
        door.openOrClose();
        return InteractionResult.SUCCESS;
    }

    /**
     * Wind charges open and close it like a hand (vanilla's own toggle would skip the animation).
     *
     * @return whether the gate has a block entity (it handled it)
     */
    public static boolean explosionHit(Level level, BlockPos pos) {
        DoorBlockEntity door = getDoor(level, pos);
        if (door == null) {
            return false;
        }
        if (!level.isClientSide()) {
            door.openOrClose();
        }
        return true;
    }

    /**
     * @return whether the gate has a block entity (it handled it)
     */
    public static boolean neighborChanged(BlockState blockState, Level level, BlockPos pos) {
        DoorBlockEntity door = getDoor(level, pos);
        if (door == null) {
            return false;
        }
        if (level.isClientSide()) {
            return true;
        }
        boolean signal = level.hasNeighborSignal(pos);
        if (signal != blockState.getValue(FenceGateBlock.POWERED)) {
            level.setBlock(pos, blockState.setValue(FenceGateBlock.POWERED, signal), Block.UPDATE_CLIENTS);
            if (door.reactsToRedstone()) {
                door.updatePowered();
            }
        }
        return true;
    }
}
