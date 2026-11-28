package net.malisis.doors.movement;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * For double doors: both doors swing open to the same side, the one hinged on the other side crossing over while it swings
 * (1.12.2: DoubleRotateMovement).
 */
public class DoubleRotateMovement implements IDoorMovement {
    private final boolean right;

    /**
     * @param right whether the doors end on the right, else on the left
     */
    public DoubleRotateMovement(boolean right) {
        this.right = right;
    }

    @Nullable
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        // The door crossing over leaves its own block
        return door.isHingeLeft() == right ? null : DoorShapes.moved(this, door, top);
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        boolean left = door.isHingeLeft();
        float hinge = DOOR_WIDTH / 2;
        Transform swing = Transform.rotate(left ? 90 : -90, 0, 1, 0, left ? 1 - hinge : hinge, 0, hinge);
        if (left != right) {
            return List.of(PartAnimation.all(swing));
        }
        float distance = 2 - DOOR_WIDTH;
        return List.of(PartAnimation.all(Transform.translate(right ? -distance : distance, 0, 0).then(swing)));
    }
}
