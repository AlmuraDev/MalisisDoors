package net.malisis.doors.movement;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.block.RustyHatchBlock;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * The rusty hatch: its wheel spins, then it swings up (or down, under a ceiling) around its edge against the wall (1.12.2:
 * RustyHatchMovement). Closing plays it backwards. The hatch has its shapes from its block, so only the animation is here.
 * <p>
 * The model's parts: Frame stays, door swings, handle spins and swings with the door; they are in the model's own frame, which
 * {@link #getModelTransform} turns to the door's.
 */
public class RustyHatchMovement implements IDoorMovement {
    public static final String DOOR = "door";
    public static final String HANDLE = "handle";

    @Nullable
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return null;
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        boolean top = isTop(door);
        Transform swing = Transform.rotate(top ? 90 : -90, 0, 0, 1, 0.125F, top ? 0.125F : 0, 0.5F).sinusoidal().during(0.5F, 1);
        Transform spin = Transform.rotate(400, 0, 1, 0, 1, 0, 1).sinusoidal().during(0, 0.5F);
        return List.of(new PartAnimation(DOOR, swing), new PartAnimation(HANDLE, swing.then(spin)));
    }

    /**
     * The model is drawn for a door facing east: turned a quarter, and lifted to the ceiling for a top hatch.
     */
    @Override
    public Transform getModelTransform(DoorBlockEntity door) {
        Transform turn = Transform.rotate(-90, 0, 1, 0, 0.5F, 0, 0.5F);
        return isTop(door) ? Transform.translate(0, 1 - 0.125F, 0).then(turn) : turn;
    }

    private static boolean isTop(DoorBlockEntity door) {
        return door.getBlockState().hasProperty(RustyHatchBlock.TOP) && door.getBlockState().getValue(RustyHatchBlock.TOP);
    }
}
