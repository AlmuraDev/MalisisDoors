package net.malisis.doors.movement;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Splits in two: the top half slides up into the ceiling, the bottom half down into the floor.
 */
public class SlidingSplitDoorMovement implements IDoorMovement {
    @Nullable
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return top ? new AABB(0, 1 - DOOR_WIDTH, 0, 1, 1, DOOR_WIDTH) : null;
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        return List.of(new PartAnimation(DoorParts.TOP, Transform.translate(0, 1 - DOOR_WIDTH, 0)),
            new PartAnimation(DoorParts.BOTTOM, Transform.translate(0, -1.1F, 0)));
    }
}
