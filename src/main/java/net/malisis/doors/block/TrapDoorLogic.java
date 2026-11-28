package net.malisis.doors.block;

import javax.annotation.Nullable;

import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.movement.DoorShapes;
import net.malisis.doors.movement.IDoorMovement;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * How an animated trapdoor behaves, for the sliding trapdoor ({@link SlidingTrapDoorBlock}) and vanilla's (through a mixin). Each
 * method returns null, or false, when the trapdoor has no block entity, so the block falls back to vanilla's behavior.
 */
public final class TrapDoorLogic {
    private TrapDoorLogic() {}

    @Nullable
    public static DoorBlockEntity getDoor(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof DoorBlockEntity door ? door : null;
    }

    @Nullable
    public static VoxelShape getShape(BlockState blockState, BlockGetter level, BlockPos pos) {
        DoorBlockEntity door = getDoor(level, pos);
        if (door == null) {
            return null;
        }
        if (door.isMoving()) {
            return Shapes.empty();
        }
        IDoorMovement movement = door.getMovement();
        return DoorShapes.toShape(door.isOpened() ? movement.getOpenBox(door, false) : movement.getClosedBox(door, false),
            blockState.getValue(TrapDoorBlock.FACING), false);
    }

    @Nullable
    public static InteractionResult use(BlockState blockState, Level level, BlockPos pos) {
        DoorBlockEntity door = getDoor(level, pos);
        if (door == null) {
            return null;
        }
        if (!level.isClientSide() && door.canUseByHand()) {
            door.openOrClose();
            scheduleWater(blockState, level, pos);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Wind charges open and close it like a hand (vanilla's own toggle would skip the animation).
     *
     * @return whether the trapdoor has a block entity (it handled it)
     */
    public static boolean explosionHit(Level level, BlockPos pos) {
        DoorBlockEntity door = getDoor(level, pos);
        if (door == null) {
            return false;
        }
        if (!level.isClientSide() && !door.getDescriptor().hasCode()) {
            door.openOrClose();
        }
        return true;
    }

    /**
     * @return whether the trapdoor has a block entity (it handled it)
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
        if (signal != blockState.getValue(TrapDoorBlock.POWERED)) {
            level.setBlock(pos, blockState.setValue(TrapDoorBlock.POWERED, signal), Block.UPDATE_CLIENTS);
            if (door.reactsToRedstone()) {
                door.updatePowered();
            }
            scheduleWater(blockState, level, pos);
        }
        return true;
    }

    /**
     * Water in a waterlogged trapdoor flows again when it moves, like vanilla's.
     */
    private static void scheduleWater(BlockState blockState, Level level, BlockPos pos) {
        if (blockState.getValue(TrapDoorBlock.WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
    }
}
