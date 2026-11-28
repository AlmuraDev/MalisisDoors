package net.malisis.doors.movement;

import java.util.List;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * A vortex: the halves whirl around the middle of the door (of the double door, if it is one) while spinning on themselves and
 * shrinking to nothing (1.12.2: SpinningAroundDoorMovement). Open, it keeps its outline, to be clicked shut, and can be walked
 * through.
 */
public class SpinningAroundDoorMovement implements IDoorMovement {
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return getClosedBox(door, top);
    }

    @Override
    public boolean hasOpenCollision(DoorBlockEntity door, boolean top) {
        return false;
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        // A double door whirls around the seam between its two doors
        float centerX = 0.5F + (door.getDoubleDoor() == null ? 0 : door.isHingeLeft() ? -0.5F : 0.5F);
        return List.of(new PartAnimation(DoorParts.BOTTOM, whirl(centerX, 0.5F)), new PartAnimation(DoorParts.TOP, whirl(centerX, 1.5F)));
    }

    private static Transform whirl(float centerX, float halfY) {
        return Transform.rotate(720, 0, 0, 1, centerX, 1, 0.5F)
            .then(Transform.rotate(-720, 0, 0, 1, 0.5F, halfY, 0.5F))
            .then(Transform.scale(0, 0, 0, 0.5F, halfY, 0.5F));
    }
}
