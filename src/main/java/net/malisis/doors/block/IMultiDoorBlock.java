package net.malisis.doors.block;

import java.util.List;

import net.malisis.doors.registry.MDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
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
     * Gets every block of the door but the door block itself.
     */
    List<BlockPos> getPartPositions(BlockPos origin, BlockState originState);

    /**
     * Puts back the door's missing parts, where nothing else is: a door converted from 1.12.2 (which reached past its block with chunk
     * collision instead) has none.
     */
    default void restoreParts(Level level, BlockPos origin, BlockState originState) {
        for (BlockPos part : getPartPositions(origin, originState)) {
            BlockState partState = level.getBlockState(part);
            if (level.isInsideBuildHeight(part.getY()) && !(partState.getBlock() instanceof DoorPartBlock) && partState.canBeReplaced()) {
                level.setBlock(part, DoorPartBlock.pointingAt(MDBlocks.DOOR_PART.get().defaultBlockState(), part, origin), Block.UPDATE_ALL);
            }
        }
    }

    /**
     * Whether entities climb one of the door's blocks.
     */
    default boolean isPartLadder(BlockGetter level, BlockPos origin, BlockState originState, BlockPos part) {
        return false;
    }
}
