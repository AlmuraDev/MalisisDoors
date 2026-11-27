package net.malisis.doors.movement;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Slides up into the ceiling: only a strip stays at the top of the doorway.
 */
public class SlidingUpDoorMovement implements IDoorMovement {
    @Nullable
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return top ? new AABB(0, 1 - DOOR_WIDTH, 0, 1, 1, DOOR_WIDTH) : null;
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        return List.of(PartAnimation.all(Transform.translate(0, 2 - DOOR_WIDTH, 0)));
    }
}
