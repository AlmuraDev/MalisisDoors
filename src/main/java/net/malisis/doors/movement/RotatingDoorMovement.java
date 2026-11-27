package net.malisis.doors.movement;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.List;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Swings around the hinge, like a vanilla door.
 */
public class RotatingDoorMovement implements IDoorMovement {
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return door.isHingeLeft() ? new AABB(1 - DOOR_WIDTH, 0, 0, 1, 1, 1) : new AABB(0, 0, 0, DOOR_WIDTH, 1, 1);
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        boolean left = door.isHingeLeft();
        float hingeX = left ? 1 - DOOR_WIDTH / 2 : DOOR_WIDTH / 2;
        return List.of(PartAnimation.all(Transform.rotate(left ? 90 : -90, 0, 1, 0, hingeX, 0, DOOR_WIDTH / 2)));
    }
}
