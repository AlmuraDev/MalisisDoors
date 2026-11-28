package net.malisis.doors.movement;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * For double doors: both doors slide the same way, one across the other's block, and end side by side in the wall (1.12.2:
 * DoubleSlideMovement).
 */
public class DoubleSlideMovement implements IDoorMovement {
    private final boolean right;

    /**
     * @param right whether the doors slide to the right, else to the left
     */
    public DoubleSlideMovement(boolean right) {
        this.right = right;
    }

    @Nullable
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        // The door crossing the other's block leaves its own
        return door.isHingeLeft() == right ? null : DoorShapes.moved(this, door, top);
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        float distance = 1 - DOOR_WIDTH + (door.isHingeLeft() == right ? 1 : 0);
        return List.of(PartAnimation.all(Transform.translate(right ? -distance : distance, 0, 0)));
    }
}
