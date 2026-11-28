package net.malisis.doors.movement;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * A big door's two leaves swing apart around their outer edges (1.12.2: CarriageDoorMovement and Door3x3Movement). Big doors have
 * their shapes from their block, so only the animation is here.
 */
public class BigDoorMovement implements IDoorMovement {
    private final String leftPart, rightPart;
    private final float leftHinge, rightHinge, angle;

    /**
     * @param leftHinge where the left leaf turns, along the door
     * @param rightHinge where the right leaf turns
     * @param angle how far the left leaf turns (the right one the other way)
     */
    public BigDoorMovement(String leftPart, String rightPart, float leftHinge, float rightHinge, float angle) {
        this.leftPart = leftPart;
        this.rightPart = rightPart;
        this.leftHinge = leftHinge;
        this.rightHinge = rightHinge;
        this.angle = angle;
    }

    /** Carriage and medieval doors: the OBJ model's Left and Right leaves, swinging past square. */
    public static BigDoorMovement carriage() {
        return new BigDoorMovement("Left", "Right", 0.5F, 3.5F, 105);
    }

    /** 3x3 doors: two leaves of a block and a half. */
    public static BigDoorMovement door3x3() {
        return new BigDoorMovement("left", "right", -1 + DOOR_WIDTH / 2, 2 - DOOR_WIDTH / 2, 90);
    }

    @Nullable
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return null;
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        float z = 1 - DOOR_WIDTH / 2;
        return List.of(new PartAnimation(leftPart, Transform.rotate(angle, 0, 1, 0, leftHinge, 0, z)),
            new PartAnimation(rightPart, Transform.rotate(-angle, 0, 1, 0, rightHinge, 0, z)));
    }
}
