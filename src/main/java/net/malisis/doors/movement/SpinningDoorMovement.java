package net.malisis.doors.movement;

import java.util.List;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Each half spins twice in the door's plane while shrinking to nothing (1.12.2: SpinningDoorMovement). Open, it keeps its outline,
 * to be clicked shut, and can be walked through.
 */
public class SpinningDoorMovement implements IDoorMovement {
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
        float turns = door.isHingeLeft() ? 720 : -720;
        return List.of(new PartAnimation(DoorParts.BOTTOM, spin(turns, 0.5F)), new PartAnimation(DoorParts.TOP, spin(turns, 1.5F)));
    }

    /**
     * Spins and shrinks around the middle of a half.
     */
    private static Transform spin(float turns, float centerY) {
        return Transform.rotate(turns, 0, 0, 0, 1, 0.5F, centerY, 0.5F).then(Transform.scale(0, 0, 0, 0.5F, centerY, 0.5F));
    }
}
