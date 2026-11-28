package net.malisis.doors.movement;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.List;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;

/**
 * Slides flat towards the hinge side, like a hatch drawn into the floor (1.12.2: SlidingTrapDoorMovement).
 */
public class SlidingTrapDoorMovement implements IDoorMovement {
    /** The thickness of the sliding trapdoor. */
    public static final float THICKNESS = DOOR_WIDTH / 2;

    @Override
    public AABB getClosedBox(DoorBlockEntity door, boolean top) {
        return slab(door);
    }

    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return slab(door).move(0, 0, -(1 - DOOR_WIDTH));
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        return List.of(PartAnimation.all(Transform.translate(0, 0, -(1 - DOOR_WIDTH))));
    }

    /**
     * The closed trapdoor: at the bottom of the block, or at the top when placed on the upper half.
     */
    public static AABB slab(DoorBlockEntity door) {
        boolean upper = door.getBlockState().hasProperty(TrapDoorBlock.HALF) && door.getBlockState().getValue(TrapDoorBlock.HALF) == Half.TOP;
        return upper ? new AABB(0, 1 - THICKNESS, 0, 1, 1, 1) : new AABB(0, 0, 0, 1, THICKNESS, 1);
    }
}
