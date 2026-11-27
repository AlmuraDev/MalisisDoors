package net.malisis.doors.movement;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.List;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Slides sideways towards the hinge.
 */
public class SlidingDoorMovement implements IDoorMovement {
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return DoorShapes.HALF.move(offset(door), 0, 0);
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        return List.of(PartAnimation.all(Transform.translate(offset(door), 0, 0)));
    }

    private static float offset(DoorBlockEntity door) {
        return door.isHingeLeft() ? 1 - DOOR_WIDTH : -1 + DOOR_WIDTH;
    }
}
