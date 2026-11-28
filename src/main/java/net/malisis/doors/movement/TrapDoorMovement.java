package net.malisis.doors.movement;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;

/**
 * A trapdoor swinging up (or down, under a ceiling) around its edge on the north side of its frame, where vanilla's open trapdoor
 * stands (1.12.2: TrapDoorMovement).
 */
public class TrapDoorMovement implements IDoorMovement {
    @Override
    public AABB getClosedBox(DoorBlockEntity door, boolean top) {
        return isUpper(door) ? new AABB(0, 1 - DOOR_WIDTH, 0, 1, 1, 1) : new AABB(0, 0, 0, 1, DOOR_WIDTH, 1);
    }

    @Nullable
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return DoorShapes.moved(this, door, false);
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        float hinge = DOOR_WIDTH / 2;
        return List.of(PartAnimation.all(isUpper(door)
            ? Transform.rotate(90, 1, 0, 0, 0.5F, 1 - hinge, hinge)
            : Transform.rotate(-90, 1, 0, 0, 0.5F, hinge, hinge)));
    }

    private static boolean isUpper(DoorBlockEntity door) {
        return door.getBlockState().hasProperty(TrapDoorBlock.HALF) && door.getBlockState().getValue(TrapDoorBlock.HALF) == Half.TOP;
    }
}
