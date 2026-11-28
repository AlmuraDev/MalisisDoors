package net.malisis.doors.movement;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * The halves swing apart: one around its side like a door, the other around its top or bottom edge like a hatch (1.12.2:
 * Rotating4WaysMovement). Open, it can be walked through.
 */
public class Rotating4WaysMovement implements IDoorMovement {
    @Nullable
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return DoorShapes.moved(this, door, top);
    }

    @Override
    public boolean hasOpenCollision(DoorBlockEntity door, boolean top) {
        return false;
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        return List.of(new PartAnimation(DoorParts.BOTTOM, swing(door, false)), new PartAnimation(DoorParts.TOP, swing(door, true)));
    }

    private static Transform swing(DoorBlockEntity door, boolean top) {
        float hinge = DOOR_WIDTH / 2;
        boolean left = door.isHingeLeft();
        boolean aroundX = top == left;
        return Transform.rotate(top ? -90 : 90, aroundX ? 1 : 0, aroundX ? 0 : 1, 0, left ? 1 - hinge : hinge, top ? 2 - hinge : hinge, hinge);
    }
}
