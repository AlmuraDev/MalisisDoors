package net.malisis.doors.movement;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Swings open when pushed and settles back closed, swinging less each time (1.12.2: SaloonDoorMovement). The model's hinge is on
 * the east side; it is turned around for a right hinge.
 */
public class SaloonDoorMovement implements IDoorMovement {
    private static final float THICKNESS = 1 / 16F;
    private static final float HINGE_X = 1 - THICKNESS / 2;

    @Nullable
    @Override
    public AABB getClosedBox(DoorBlockEntity door, boolean top) {
        return getOpenBox(door, top);
    }

    /**
     * Where it can be clicked: the swinging panel, from a quarter block up to a quarter block below the top. It has no collision.
     */
    @Nullable
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return new AABB(0, top ? 0 : 0.25F, 0.5F - THICKNESS / 2, 1, top ? 0.75F : 1, 0.5F + THICKNESS / 2);
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        float angle = door.isHingeLeft() ? 90 : -90;
        if (door.isBackward()) {
            angle = -angle;
        }
        // Out, back past closed, out a bit, and back to closed
        Transform swing = swing(angle).during(0, 0.25F)
            .then(swing(-angle * 1.5F).during(0.25F, 0.5F))
            .then(swing(angle * 0.75F).during(0.5F, 0.75F))
            .then(swing(-angle * 0.25F).during(0.75F, 1));
        return List.of(PartAnimation.all(swing));
    }

    private static Transform swing(float angle) {
        return Transform.rotate(angle, 0, 1, 0, HINGE_X, 0, 0.5F).sinusoidal();
    }

    @Override
    public Transform getModelTransform(DoorBlockEntity door) {
        return door.isHingeLeft() ? null : Transform.rotate(180, 0, 1, 0, 0.5F, 0, 0.5F);
    }
}
