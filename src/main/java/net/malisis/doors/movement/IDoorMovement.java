package net.malisis.doors.movement;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * How a door moves (1.12.2: IDoorMovement): its shape when open and its animation. Both are in the door's own frame: block
 * coordinates of one half, the door facing south, closed along the north edge (z 0 to {@link DoorShapes#DOOR_WIDTH}).
 * <p>
 * Movements are common code: the server uses the shapes, the client the animations too.
 */
public interface IDoorMovement {
    /**
     * Gets the shape of one half when the door is open.
     *
     * @param top the top half, else the bottom one
     * @return the box (it may reach out of the block, it is cut to it), or null for none
     */
    @Nullable
    AABB getOpenBox(DoorBlockEntity door, boolean top);

    /**
     * Gets the shape of one half when the door is closed.
     */
    @Nullable
    default AABB getClosedBox(DoorBlockEntity door, boolean top) {
        return DoorShapes.HALF;
    }

    /**
     * Whether an open half stops entities. Some open doors keep their outline, to be clicked shut, but can be walked through
     * (1.12.2: no COLLISION bounding box).
     */
    default boolean hasOpenCollision(DoorBlockEntity door, boolean top) {
        return true;
    }

    /**
     * Gets how opaque the door is, as far as it has opened: 1 opaque, 0 gone (1.12.2: AlphaTransform).
     */
    default float getAlpha(DoorBlockEntity door, float progress) {
        return 1;
    }

    /**
     * Gets how the parts move while opening: progress 0 is closed and 1 open; closing plays it backwards.
     */
    List<PartAnimation> getAnimations(DoorBlockEntity door);

    /**
     * Gets how the model is placed before it moves (a model drawn for one hinge side turned for the other, for instance), or null.
     * It is applied in full (progress 1).
     */
    @Nullable
    default Transform getModelTransform(DoorBlockEntity door) {
        return null;
    }
}
