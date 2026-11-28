package net.malisis.doors.movement;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * The halves slide apart: one sideways into the wall, the other up or down (1.12.2: Sliding4WaysMovement).
 */
public class Sliding4WaysMovement implements IDoorMovement {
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
        boolean left = door.isHingeLeft();
        float distance = left ? 1 - DOOR_WIDTH : -1 + DOOR_WIDTH;
        Transform sideways = Transform.translate(distance, 0, 0);
        Transform vertical = Transform.translate(0, distance, 0);
        return List.of(new PartAnimation(DoorParts.TOP, left ? vertical : sideways),
            new PartAnimation(DoorParts.BOTTOM, left ? sideways : vertical));
    }
}
