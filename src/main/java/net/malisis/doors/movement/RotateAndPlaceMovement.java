package net.malisis.doors.movement;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Turns a quarter around the middle of its edge in the first half of the movement, then moves to the side of the block (1.12.2:
 * RotateAndPlaceMovement).
 */
public class RotateAndPlaceMovement implements IDoorMovement {
    @Nullable
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return DoorShapes.moved(this, door, top);
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        Transform turn = Transform.rotate(door.isHingeLeft() ? 90 : -90, 0, 1, 0, 0.5F, 0, 0).during(0, 0.5F);
        Transform place = Transform.translate(0, 0, 0.5F - DOOR_WIDTH).during(0.5F, 1);
        return List.of(PartAnimation.all(turn.then(place)));
    }
}
