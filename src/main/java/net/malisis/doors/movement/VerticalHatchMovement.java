package net.malisis.doors.movement;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.List;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * The reinforced door: its wheel spins to unlock it, then it swings open around the hinge (1.12.2: VerticalHatchMovement). Closing
 * plays it backwards: it swings shut, then the wheel locks it.
 * <p>
 * The model's parts: Frame stays, Door swings, Handle spins and swings with the door.
 */
public class VerticalHatchMovement implements IDoorMovement {
    public static final String DOOR = "Door";
    public static final String HANDLE = "Handle4";

    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return door.isHingeLeft() ? new AABB(1 - DOOR_WIDTH, 0, 0, 1, 1, 1) : new AABB(0, 0, 0, DOOR_WIDTH, 1, 1);
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        boolean left = door.isHingeLeft();
        Transform swing = Transform.rotate(left ? 90 : -90, 0, 1, 0, left ? 1 : 0, 0, DOOR_WIDTH).during(0.5F, 1);
        Transform spin = Transform.rotate(45, 600, 0, 0, 1, 0.5F, 1.03125F, 0.5F).sinusoidal().during(0, 0.5F);
        return List.of(new PartAnimation(DOOR, swing), new PartAnimation(HANDLE, swing.then(spin)));
    }
}
