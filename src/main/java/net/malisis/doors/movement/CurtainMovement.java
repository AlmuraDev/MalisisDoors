package net.malisis.doors.movement;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.List;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Bunches up against the hinge side (1.12.2 moved the far side's vertices; squeezing the panel towards the hinge does the same).
 */
public class CurtainMovement implements IDoorMovement {
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return door.isHingeLeft() ? new AABB(1 - DOOR_WIDTH, 0, 0, 1, 1, DOOR_WIDTH) : new AABB(0, 0, 0, DOOR_WIDTH, 1, DOOR_WIDTH);
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        return List.of(PartAnimation.all(Transform.scale(DOOR_WIDTH, 1, 1, door.isHingeLeft() ? 1 : 0, 0, 0)));
    }
}
