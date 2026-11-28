package net.malisis.doors.movement;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Swings out around the hinge in the first half of the movement, then slides back along itself into the doorway (1.12.2:
 * RotateAndSlideMovement).
 */
public class RotateAndSlideMovement implements IDoorMovement {
    @Nullable
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return DoorShapes.moved(this, door, top);
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        boolean left = door.isHingeLeft();
        float hinge = DOOR_WIDTH / 2;
        Transform swing = Transform.rotate(left ? -90 : 90, 0, 1, 0, left ? 1 - hinge : hinge, 0, hinge).during(0, 0.5F);
        Transform slide = Transform.translate(left ? 1 - DOOR_WIDTH : -1 + DOOR_WIDTH, 0, 0).during(0.5F, 1);
        return List.of(PartAnimation.all(swing.then(slide)));
    }
}
