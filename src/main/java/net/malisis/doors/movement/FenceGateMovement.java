package net.malisis.doors.movement;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * A fence gate's halves swing away from the player around their posts; a double gate swings as one leaf each, around its outer post
 * (1.12.2: FenceGateMovement). In the door's own frame the gate runs along X through the middle of the block, and opens towards +Z
 * (the way it faces, which is the way the player opening it looked).
 */
public class FenceGateMovement implements IDoorMovement {
    public static final String LEFT = "left";
    public static final String RIGHT = "right";
    /** Where the posts' pivots are, from the block edges. */
    private static final float HINGE = 0.0625F;

    @Nullable
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        // An open gate has no shape of its own: the block's (vanilla) shape is used
        return null;
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        Transform right = Transform.rotate(-90, 0, 1, 0, HINGE, 0, 0.5F);
        Transform left = Transform.rotate(90, 0, 1, 0, 1 - HINGE, 0, 0.5F);
        DoorBlockEntity other = door.getDoubleDoor();
        if (other != null) {
            // The leaf turns around the post away from the other gate
            // The frame's +X is the facing's counter clockwise side
            boolean otherOnPlusX = other.getBlockPos().equals(door.getBlockPos().relative(door.getFacing().getCounterClockWise()));
            return List.of(PartAnimation.all(otherOnPlusX ? right : left));
        }
        return List.of(new PartAnimation(RIGHT, right), new PartAnimation(LEFT, left));
    }
}
