package net.malisis.doors.block;

import javax.annotation.Nullable;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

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
        FENCE_GATE,
        /** A 3x3 door's two leaves, one texture over the whole door. */
        BIG_3X3,
        /** The rusty hatch's OBJ model: its parts with their own textures, and rungs down its shaft. */
        RUSTY_HATCH,
        /** A garage door panel, the top one of its column with the door's top texture on its faces. */
        GARAGE,
        /** A custom door: a frame and two panels, with the textures of the blocks it was made of. */
        CUSTOM,
        /** A vanilla door or trapdoor: its own closed block model, moved by the movement. */
        VANILLA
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

    /**
     * Gets the world area where players open the door with proximity detection, or null for a door's usual area.
     */
    @Nullable
    default AABB getDetectionArea(DoorBlockEntity door) {
        return null;
    }
}
