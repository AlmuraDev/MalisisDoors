package net.malisis.doors.block;

import javax.annotation.Nullable;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block animated by a {@link DoorBlockEntity}: doors, trapdoors, fence gates.
 */
public interface IDoorBlock {
    /**
     * How the door renderer draws a block.
     */
    enum DoorModel {
        /** Two door panels, one per half, with the block's door textures. */
        PANELS,
        /** An OBJ model's parts, with one texture. */
        OBJ,
        /** A slab, with one texture. */
        TRAPDOOR,
        /** A fence gate's two halves, with the texture of the blocks around it. */
        FENCE_GATE
    }

    /**
     * Gets how the door behaves until the door factory changes it.
     */
    DoorDescriptor getDefaultDescriptor();

    DoorModel getDoorModel();

    /**
     * Gets the texture of the block, under block/: the start of the door textures' names for {@link DoorModel#PANELS}.
     */
    String getTextureName();

    /**
     * Gets the OBJ model of the block, under models/, for {@link DoorModel#OBJ}.
     */
    @Nullable
    default String getObjModel() {
        return null;
    }

    /**
     * Whether the block gets redstone power.
     */
    boolean hasSignal(Level level, BlockPos pos, BlockState blockState);

    /**
     * Gets the door that opens and closes with this one, if any.
     */
    @Nullable
    DoorBlockEntity findDoubleDoor(DoorBlockEntity door);
}
