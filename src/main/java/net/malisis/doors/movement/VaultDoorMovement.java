package net.malisis.doors.movement;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Both halves turn a quarter in the door's plane around their hinge-side corners, one into the wall and one into the floor or
 * ceiling (1.12.2: VaultDoorMovement).
 */
public class VaultDoorMovement implements IDoorMovement {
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
        float hingeX = door.isHingeLeft() ? 1 - hinge : hinge;
        return List.of(new PartAnimation(DoorParts.BOTTOM, Transform.rotate(-90, 0, 0, 1, hingeX, hinge, 0.5F)),
            new PartAnimation(DoorParts.TOP, Transform.rotate(-90, 0, 0, 1, hingeX, 2 - hinge, 0.5F)));
    }
}
