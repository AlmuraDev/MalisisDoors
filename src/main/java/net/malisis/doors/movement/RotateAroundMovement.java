package net.malisis.doors.movement;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Turns a quarter around the middle of the block, ending along its side (1.12.2: RotateAroundMovement).
 */
public class RotateAroundMovement implements IDoorMovement {
    @Nullable
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return DoorShapes.moved(this, door, top);
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        return List.of(PartAnimation.all(Transform.rotate(door.isHingeLeft() ? -90 : 90, 0, 1, 0, 0.5F, 0, 0.5F)));
    }
}
