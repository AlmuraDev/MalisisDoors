package net.malisis.doors.movement;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Splits in two: the bottom half folds down onto the floor, the top half up against the ceiling (1.12.2: RotatingSplitMovement).
 */
public class RotatingSplitDoorMovement implements IDoorMovement {
    @Nullable
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return DoorShapes.moved(this, door, top);
    }

    @Override
    public boolean hasOpenCollision(DoorBlockEntity door, boolean top) {
        return top;
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        float hinge = DOOR_WIDTH / 2;
        return List.of(new PartAnimation(DoorParts.BOTTOM, Transform.rotate(90, 1, 0, 0, 0.5F, hinge, hinge)),
            new PartAnimation(DoorParts.TOP, Transform.rotate(-90, 1, 0, 0, 0.5F, 2 - hinge, hinge)));
    }
}
