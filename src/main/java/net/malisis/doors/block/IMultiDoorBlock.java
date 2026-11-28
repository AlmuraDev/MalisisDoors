package net.malisis.doors.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A door bigger than a block, whose other blocks are {@link DoorPartBlock}s pointing back at it.
 */
public interface IMultiDoorBlock {
    /**
     * Gets the shape of one of the door's blocks.
     *
     * @param origin this door block's position
     * @param originState this door block's state
     * @param part the position of the block (a part, or this block itself)
     */
    VoxelShape getPartShape(BlockGetter level, BlockPos origin, BlockState originState, BlockPos part);

    /**
     * Gets what stops entities in one of the door's blocks: its shape, unless the door lets them through.
     */
    default VoxelShape getPartCollisionShape(BlockGetter level, BlockPos origin, BlockState originState, BlockPos part) {
        return getPartShape(level, origin, originState, part);
    }

    /**
     * Whether entities climb one of the door's blocks.
     */
    default boolean isPartLadder(BlockGetter level, BlockPos origin, BlockState originState, BlockPos part) {
        return false;
    }
}
